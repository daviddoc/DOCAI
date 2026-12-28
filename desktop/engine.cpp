#include "advanced.h"
#include "llama.h"
#include "loop.h"
#include "mtmd-helper.h"
#include <chrono>
#include <fstream>

#include <cmath>
#include <cstdio>
#include <iostream>
#include <nlohmann/json.hpp>
#include <sys/stat.h>
using Json = nlohmann::json;
#include <algorithm>
#include <atomic>
#include <memory>
#include <mutex>
#include <string>
#include <vector>
using namespace std;
namespace {
atomic<bool> stopped{false};
mutex serial;
once_flag init;
llama_model *model = nullptr;
string loaded;
int layers = 0, requested = 0;
bool askedHead = false, hasHead = false;
ggml_backend_dev_t cpuOnly[] = {nullptr};
struct Session {
    unique_ptr<llama_context, decltype(&llama_free)> ctx{nullptr, llama_free};
    vector<llama_token> ids;
    bool compatible = false, compact = false, fast = false;
    ggml_type actual = GGML_TYPE_F16;
    int window = 0, threads = 0, batch = 0;
    int64_t key = 0;
    void clear() {
        ctx.reset();
        ids.clear();
    }
};
Session cache;
// Cache only completed runs. Never reuse memory from a failed or aborted decode.
struct Guard {
    bool keep = false;
    ~Guard() {
        if (!keep)
            cache.clear();
    }
};
void unload() {
    cache.clear();
    if (model)
        llama_model_free(model);
    model = nullptr;
    loaded.clear();
}
bool aborting(void *) { return stopped.load(); }
atomic<int> progress{-1};
struct ResetProgress {
    ~ResetProgress() { progress = -1; }
};
bool loading(float part, void *report) {
    if (report)
        progress = int(100 * part);
    return !stopped.load();
}
} // namespace
static void notify(const Json &msg) { cout << msg.dump() << endl; }
int infer(const Json &job, Json &stats) try {
    string path = job.at("path");
    vector<string> values = job.at("messages");
    int n = values.size(), context = job.value("ctx", 4096), limit = job.value("limit", 1024),
        threads = job.value("threads", 6), batch = job.value("batch", 256);
    float temp = job.value("temp", 0.5f);
    bool compact = job.value("compact", false), shift = true, fast = false, safe = false;
    int64_t session = job.value("session", 1LL);
    int reason = job.value("reason", 2), gpu = std::clamp(job.value("gpu",0),0,999);
    auto flag = [&](const char *k) {
        return job.value(k, false);
    };
    auto integer = [&](const char *k) {
        return job.value(k, 0);
    };
    auto put = [&](const char *k, int v) {
        stats[k] = v;
    };
    auto bytes = [&](const char *k) {
        return job.value(k, string());
    };
    string disk = bytes("kvPath"), proj = bytes("projector"), media;
    if (!proj.empty() && n && !bytes("image").empty()) {
        ifstream f(bytes("image"), ios::binary);
        if (!f)
            return -11;
        media.assign(istreambuf_iterator<char>(f), {});
        if (media.empty())
            return -11;
    }
    bool vision = !media.empty();
    lock_guard<mutex> lock(serial);
    call_once(init, [] { llama_backend_init(); });
    if (stopped)
        return -9;
    ResetProgress resetProgress;
    if (batch < 32 || batch > 512)
        return -4;
    if (n && (n < 2 || n % 2 || context < 512 || limit <= 0 || limit >= context))
        return -4;
    bool head = flag("mtp") && !gpu;
    bool hot = path == loaded && model && gpu == requested && head == askedHead;
    put("hot", hot);
    if (!hot) {
        unload();
        auto p = llama_model_default_params();
        p.progress_callback = loading;
        p.progress_callback_user_data = &progress;
        hasHead = p.load_mtp = head && integratedHead(path);
        askedHead = head;
        layers = gpu > 0 && llama_supports_gpu_offload() ? gpu : 0;
        p.n_gpu_layers = layers;
        if (!layers)
            p.devices = cpuOnly;
        model = llama_model_load_from_file(path.c_str(), p);
        if (!model && layers && !stopped) {
            layers = p.n_gpu_layers = 0;
            p.devices = cpuOnly;
            model = llama_model_load_from_file(path.c_str(), p);
        }
        if (!model)
            return stopped ? -9 : -1;
        loaded = path;
        requested = gpu;
    }
    if (!llama_model_has_decoder(model) || llama_model_has_encoder(model)) {
        unload();
        return -1;
    }
    progress = -1;
    if (n == 0 && !context)
        return 0;
    if (context < 512 || threads < 1)
        return -4;
    if (llama_model_n_ctx_train(model) > 0 && context > llama_model_n_ctx_train(model))
        return -7;
    auto vocab = llama_model_get_vocab(model);
    const char *tmpl = llama_model_chat_template(model, nullptr);
    char architecture[96] = {};
    llama_model_meta_val_str(model, "general.architecture", architecture, sizeof(architecture));
    string arch = architecture;
    bool speculate = hasHead && !vision && llama_model_n_layer_nextn(model) == 1 && session > 0;
    put("gpuLayers",layers);
    put("mtpState", flag("mtp") ? 1 : 0);
    const bool gem4 = arch == "gemma4";
    const bool compatible = gem4 && job.value("stableGemma", true);
    if (compatible)
        compact = false;
    const bool q3 = (arch == "qwen3" || arch == "qwen3moe") && tmpl &&
                    string(tmpl).find("enable_thinking") != string::npos;
    unique_ptr<mtmd_context, decltype(&mtmd_free)> mm(nullptr, mtmd_free);
    unique_ptr<mtmd_bitmap, decltype(&mtmd_bitmap_free)> bitmap(nullptr, mtmd_bitmap_free);
    unique_ptr<mtmd_input_chunks, decltype(&mtmd_input_chunks_free)> chunks(nullptr, mtmd_input_chunks_free);
    if (vision) {
        cache.clear();
        if (proj.empty())
            return -11;
        auto mp = mtmd_context_params_default();
        mp.use_gpu = false;
        mp.n_threads = threads;
        mp.warmup = false;
        mm.reset(mtmd_init_from_file(proj.c_str(), model, mp));
        if (!mm || !mtmd_support_vision(mm.get()))
            return -11;
        auto w = mtmd_helper_bitmap_init_from_buf(mm.get(), (const unsigned char *)media.data(), media.size(),
                                                  false, mtmd_helper_init_opt_default());
        bitmap.reset(w.bitmap);
        if (!bitmap)
            return -11;
        values.back() = string(mtmd_default_marker()) + "\n" + values.back();
    }
    ModelTemplate renderer;
    bool useJinja = flag("jinja") && tmpl && *tmpl && !vision;
    put("templateState", flag("jinja") ? 1 : 0);
    int maxHistory = integer("historyBudget");
    auto tokens = [&](const string &text) {
        return text.empty() ? 0
                            : abs(llama_tokenize(vocab, text.data(), text.size(), nullptr, 0, false, true));
    };
    if (n && integer("personaBudget") > 0) {
        if (tokens(bytes("personaText")) > integer("personaBudget"))
            return -21;
        if (tokens(bytes("memoryText")) > integer("memoryBudget"))
            return -22;
        if (tokens(bytes("docText")) > integer("docBudget"))
            return -23;
    }
    auto encode = [&](int omit, vector<llama_token> &out) -> int {
        if (stopped)
            return -9;
        int skip = 1 + 2 * omit;
        string prompt;
        if (useJinja) {
            try {
                prompt = renderer.render(tmpl, vocab, values, skip, reason);
                put("templateState", 2);
            } catch (...) {
                useJinja = false;
                put("templateState", 1);
            }
        }
        if (!prompt.empty()) {
        } else if (gem4) {
            prompt = "<|turn>system\n";
            if (reason == 1)
                prompt += "<|think|>\n";
            prompt += values[0] + "<turn|>\n";
            for (int i = skip; i < n; i++)
                prompt += (i % 2 ? "<|turn>user\n" : "<|turn>model\n") + values[i] + "<turn|>\n";
            prompt += "<|turn>model\n";
        } else {
            vector<llama_chat_message> chat = {{"system", values[0].c_str()}};
            for (int i = skip; i < n; i++)
                chat.push_back({i % 2 ? "user" : "assistant", values[i].c_str()});
            vector<char> buf(4096);
            int size =
                llama_chat_apply_template(tmpl, chat.data(), chat.size(), true, buf.data(), buf.size());
            if (size < 0)
                return -5;
            if (size >= (int)buf.size()) {
                buf.resize(size + 1);
                size =
                    llama_chat_apply_template(tmpl, chat.data(), chat.size(), true, buf.data(), buf.size());
                if (size < 0 || size >= (int)buf.size())
                    return -5;
            }
            prompt.assign(buf.data(), size);
            if (q3 && reason == 2)
                prompt += "<think>\n\n</think>\n\n";
        }
        bool bos = true;
        auto bid = llama_vocab_bos(vocab);
        if (bid != LLAMA_TOKEN_NULL) {
            auto b = llama_vocab_get_text(vocab, bid);
            if (b && prompt.find(b) == 0)
                bos = false;
        }
        if (vision) {
            chunks.reset(mtmd_input_chunks_init());
            mtmd_input_text text{prompt.c_str(), prompt.size(), bos, true};
            const mtmd_bitmap *b = bitmap.get();
            if (mtmd_tokenize(mm.get(), chunks.get(), &text, &b, 1))
                return -11;
            int size = mtmd_helper_get_n_tokens(chunks.get());
            return size > context - limit ? -4 : size;
        }
        out.resize(context - limit);
        int count = llama_tokenize(vocab, prompt.data(), prompt.size(), out.data(), out.size(), bos, true);
        if (count < 0)
            return -4;
        if (!count)
            return -5;
        out.resize(count);
        return count;
    };
    vector<llama_token> ids;
    int skipped = 0, total = (n - 2) / 2;
    if (maxHistory > 0 && total) {
        int used = 0;
        for (int j = n - 3; j >= 1; j -= 2) {
            used += tokens(values[j]) + tokens(values[j + 1]);
            if (used > maxHistory) {
                skipped = (j + 1) / 2;
                break;
            }
        }
        if (skipped && !shift)
            return -24;
    }
    int count = n ? encode(skipped, ids) : 0;
    if (count == -4 && shift && total) {
        // Only test logarithmically many suffixes; retain complete user/assistant pairs.
        int low = skipped + 1;
        skipped = total;
        count = encode(total, ids);
        if (count < 0)
            return count;
        int lo = low, hi = total;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            vector<llama_token> candidate;
            int size = encode(mid, candidate);
            if (size == -4) {
                lo = mid + 1;
                continue;
            }
            if (size < 0)
                return size;
            hi = mid;
            skipped = mid;
            ids.swap(candidate);
            count = size;
        }
    }
    if (count < 0)
        return count;
    if (vision && skipped) {
        count = encode(skipped, ids);
        if (count < 0)
            return count;
    }
    put("input", count);
    put("skipped", skipped);
    auto cp = llama_context_default_params();
    cp.n_ctx = context;
    cp.n_batch = batch;
    cp.n_ubatch = min(128, batch);
    cp.n_threads = cp.n_threads_batch = threads;
    cp.abort_callback = aborting;
    if (hasHead)
        cp.n_rs_seq = 2;
    cp.flash_attn_type = compatible ? LLAMA_FLASH_ATTN_TYPE_DISABLED : LLAMA_FLASH_ATTN_TYPE_AUTO;
    if (!layers) {
        cp.offload_kqv = false;
        cp.op_offload = false;
    }
    if (compatible) {
        cp.type_k = cp.type_v = GGML_TYPE_F16;
        cp.n_ubatch = std::min(cp.n_ubatch, 64u);
    }
    if (compact)
        cp.type_k = GGML_TYPE_Q8_0;
    Guard guard;
    const bool canCache =
        !vision && session > 0 && !llama_model_is_recurrent(model) && !llama_model_is_hybrid(model);
    size_t reused = 0;
    const bool fits = cache.ctx && compatible == cache.compatible && fast == cache.fast &&
                      compact == cache.compact && context == cache.window && threads == cache.threads &&
                      batch == cache.batch;
    // Opening another compatible chat must not destroy the live prefix until it actually sends.
    if (!n && fits) {
        guard.keep = true;
        return 0;
    }
    const bool reuseArena = fits && !vision && llama_get_memory(cache.ctx.get()) != nullptr;
    if (canCache && reuseArena && cache.key == session) {
        auto mem = llama_get_memory(cache.ctx.get());
        while (reused + 1 < ids.size() && reused < cache.ids.size() && cache.ids[reused] == ids[reused])
            ++reused;
        if (!mem || !reused || llama_memory_seq_pos_max(mem, 0) != (int)cache.ids.size() - 1 ||
            (reused < cache.ids.size() &&
             (llama_memory_seq_pos_min(mem, 0) > 0 || !llama_memory_seq_rm(mem, 0, reused, -1))))
            reused = 0;
    }
    auto &ctx = cache.ctx;
    if (reuseArena) {
        cp.type_k = cache.actual;
        if (!reused && !cache.ids.empty()) {
            llama_memory_clear(llama_get_memory(ctx.get()), true);
            cache.ids.clear();
        }
    } else {
        cache.clear();
        ctx.reset(llama_init_from_model(model, cp));
        if (!ctx && compact) {
            cp.type_k = GGML_TYPE_F16;
            ctx.reset(llama_init_from_model(model, cp));
        }
        if (!ctx)
            return -2;
    }
    cache.compatible = compatible;
    cache.compact = compact;
    cache.fast = fast;
    cache.actual = cp.type_k;
    cache.key = session;
    cache.threads = threads;
    cache.window = context;
    cache.batch = batch;
    if (!n) {
        guard.keep = true;
        return 0;
    }
    Lookahead proposal;
    if (speculate) {
        if (!proposal.init(model, ctx.get(), cp))
            return -25;
        put("mtpState", 2);
    }
    if (!canCache || speculate || gpu || disk.size()<4 || disk.substr(disk.size()-3)!=".kv") disk.clear();
    if (!disk.empty()) {
        struct stat st{};

        if (!reused && !stat(disk.c_str(), &st) && st.st_size>0 && st.st_size<270000000) {
            vector<llama_token> prior(context);
            size_t got = 0;
            if (llama_state_seq_load_file(ctx.get(), disk.c_str(), 0, prior.data(), prior.size(), &got) &&
                got <= prior.size()) {
                while (reused + 1 < ids.size() && reused < got && prior[reused] == ids[reused])
                    ++reused;
                auto mem = llama_get_memory(ctx.get());
                if (!mem || !got || llama_memory_seq_pos_max(mem, 0) != (int)got - 1 ||
                    (reused < got &&
                     (llama_memory_seq_pos_min(mem, 0) > 0 || !llama_memory_seq_rm(mem, 0, reused, -1))))
                    reused = 0;
            }
            put("diskTokens",reused);
            if (!reused)
                llama_memory_clear(llama_get_memory(ctx.get()), true);
        }
    }
    if (vision) {
        llama_pos pos = 0;
        if (mtmd_helper_eval_chunks(mm.get(), ctx.get(), chunks.get(), 0, 0, batch, true, &pos))
            return stopped ? -9 : -11;
        chunks.reset();
        bitmap.reset();
        mm.reset();
    }
    put("reused", reused);
    for (size_t i = reused; i < ids.size(); i += batch) {
        if (stopped)
            return -9;
        progress = 1000 + int(i * 100 / ids.size());
        int len = min<size_t>(batch, ids.size() - i);
        if (llama_decode(ctx.get(), llama_batch_get_one(ids.data() + i, len)) != 0)
            return stopped ? -9 : -3;
        if (speculate && !proposal.ingest(ctx.get(), ids.data() + i, i, len))
            return stopped ? -9 : -25;
    }
    progress = -1;
    cache.ids = std::move(ids);
    unique_ptr<llama_sampler, decltype(&llama_sampler_free)> sam(
        llama_sampler_chain_init(llama_sampler_chain_default_params()), llama_sampler_free);
    LoopGuard repetition;
    int profile = integer("profile");
    if (temp > 0) {
        llama_sampler_chain_add(sam.get(), llama_sampler_init_penalties(llama_vocab_n_tokens(vocab),
                                                                        profile == 1 ? 128 : 64,
                                                                        profile == 1   ? 1.10f
                                                                        : profile == 2 ? 1.02f
                                                                                       : 1.05f,
                                                                        0.0f, 0.0f));
        llama_sampler_chain_add(sam.get(), llama_sampler_init_top_k(profile == 1   ? 24
                                                                    : profile == 2 ? 64
                                                                                   : 40));
        llama_sampler_chain_add(sam.get(), llama_sampler_init_top_p(profile == 1   ? 0.85f
                                                                    : profile == 2 ? 0.95f
                                                                                   : 0.9f,
                                                                    1));
        if (profile == 1)
            llama_sampler_chain_add(sam.get(), llama_sampler_init_min_p(0.05f, 1));
        llama_sampler_chain_add(sam.get(), llama_sampler_init_temp(temp));
        llama_sampler_chain_add(sam.get(), llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
    } else
        llama_sampler_chain_add(sam.get(), llama_sampler_init_greedy());
    vector<char> b(256);
    string pending;
    auto last = chrono::steady_clock::now();
    auto flush = [&](int count) {
        if (pending.empty())
            return true;
        string hex;
        for (unsigned char c : pending) {
            hex += "0123456789abcdef"[c >> 4];
            hex += "0123456789abcdef"[c & 15];
        }
        notify({{"hex", hex}, {"tokens", count}});
        pending.clear();
        last = chrono::steady_clock::now();
        return true;
    };
    auto finish = [&](int count) {
        put("tries", proposal.tries);
        put("hits", proposal.hits);
        if (!flush(count))
            return -3;
        guard.keep = canCache;
        if (!disk.empty() && count>0 && cache.ids.size()>=64) {
            const auto tempFile=disk+".tmp";
            try {
                auto bytes=llama_state_seq_get_size(ctx.get(),0);
                if (bytes>0 && bytes<=256ULL*1024*1024 &&
                    llama_state_seq_save_file(ctx.get(),tempFile.c_str(),0,cache.ids.data(),cache.ids.size())) {
#ifdef _WIN32
                    std::remove(disk.c_str());
#endif
                    put("savedKV",std::rename(tempFile.c_str(),disk.c_str())==0);
                }
            } catch (...) {}
            std::remove(tempFile.c_str());
        }
        return count;
    };
    for (int i = 0; i < limit; ++i) {
        if (stopped) {
            flush(i);
            return -9;
        }
        if (proposal.pending == LLAMA_TOKEN_NULL && (i == 0 || i % 16 == 0)) {
            auto logits = llama_get_logits_ith(ctx.get(), -1);
            if (!logits)
                return -12;
            bool valid = false;
            for (int j = 0; j < llama_vocab_n_tokens(vocab); j++) {
                if (std::isnan(logits[j]) || logits[j] == INFINITY)
                    return -12;
                valid |= std::isfinite(logits[j]);
            }
            if (!valid)
                return -12;
        }
        bool decoded = proposal.accepted;
        auto token = proposal.pending == LLAMA_TOKEN_NULL ? llama_sampler_sample(sam.get(), ctx.get(), -1)
                                                          : proposal.pending;
        proposal.pending = LLAMA_TOKEN_NULL;
        proposal.accepted = false;
        if (llama_vocab_is_eog(vocab, token))
            return finish(i);
        int len = llama_token_to_piece(vocab, token, b.data(), b.size(), 0, true);
        if (len < 0) {
            b.resize(-len);
            len = llama_token_to_piece(vocab, token, b.data(), b.size(), 0, true);
        }
        if (len < 0)
            return -3;
        if (repetition.push(b.data(), len))
            return -13;
        pending.append(b.data(), len);
        if ((i == 0 || pending.size() >= 256 ||
             chrono::steady_clock::now() - last >= chrono::milliseconds(55)) &&
            !flush(i + 1))
            return -3;
        if (i + 1 < limit) {
            if (!decoded && speculate && i + 2 < limit) {
                if (!proposal.verify(ctx.get(), sam.get(), token, cache.ids.size(),
                                     llama_vocab_n_tokens(vocab)))
                    return stopped ? -9 : -25;
            } else if (!decoded && llama_decode(ctx.get(), llama_batch_get_one(&token, 1)))
                return stopped ? -9 : -3;
            cache.ids.push_back(token);
        }
    }
    return finish(limit);
} catch (...) {
    return -6;
}

int main() {
    string line;
    while (getline(cin, line)) {
        Json stats = Json::object();
        try {
            auto job = Json::parse(line);
            if (job.value("release", false)) {
                unload();
                stats["released"] = true;
            } else
                stats["code"] = infer(job, stats);
        } catch (...) {
            stats["code"] = -6;
        }
        notify(stats);
    }
    unload();
}
