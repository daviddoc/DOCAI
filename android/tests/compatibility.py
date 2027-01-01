"""Simula la carga de ChatGPT y la lista de artefactos sin contactar con las webs."""
import os
from pathlib import Path
from playwright.sync_api import sync_playwright

assets = Path(__file__).resolve().parents[1] / 'assets'
def asset(name):
    return (assets / name).read_text()
install = '(' + asset('chat-ready.js') + ')(()=>{'+asset('retain.js')+'\n;'+asset('code.js')+'})'
with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path=os.getenv('CHROMIUM'))
    page = browser.new_page()
    page.route('**/*',lambda r:r.fulfill(content_type='text/html',body='<body></body>'))
    page.goto('https://chatgpt.com/')
    page.evaluate('window.createBefore=URL.createObjectURL;true')
    page.set_content('<form id="challenge-form"></form><div id="prompt-textarea"></div>')
    page.evaluate(install)
    assert page.evaluate('URL.createObjectURL===createBefore && !window.__docaiListFiles')
    page.set_content('<main></main>')
    page.evaluate(install)
    assert page.evaluate('URL.createObjectURL===createBefore')
    page.evaluate('document.querySelector("main").innerHTML=\'<div id="prompt-textarea"></div>\'')
    page.wait_for_function('typeof window.__docaiListFiles==="function"',timeout=3000)
    page.goto('https://challenges.cloudflare.com/')
    page.evaluate('window.createBefore=URL.createObjectURL;window.docaiFrame={}')
    page.evaluate(asset('frame-download.js'))
    assert page.evaluate('URL.createObjectURL===createBefore && !window.__docaiFrameInstalled')
    page.goto('https://github.com/x/y/actions/runs/15')
    link='/x/y/actions/runs/15/artifacts/123?sig=A%2Fb'
    page.set_content(f'<a href="{link}">Android</a><a href="{link}">Duplicado</a><a href="https://github.com.example.org{link}">Otro</a>')
    assert page.evaluate(asset('github-artifacts.js'))==[['https://github.com'+link,'Android']]
    print('Carga diferida, verificación sin adaptaciones y enlaces de GitHub OK')
    browser.close()
