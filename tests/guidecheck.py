from pathlib import Path
import hashlib
from playwright.sync_api import sync_playwright
root = Path(__file__).resolve().parent.parent
guide = root/'dist/AirBuds-1.0-beta.5-guide.html'
digest = hashlib.sha256((root/'dist/AirBuds-1.0-beta.5.apk').read_bytes()).hexdigest()
with sync_playwright() as pw:
    chrome = pw.chromium.launch(channel="chrome", headless=True)
    for w, h in ((320,690),(344,800),(854,702),(1120,850)):
        page = chrome.new_page(viewport={"width":w,"height":h},offline=True,color_scheme="dark" if w in (320,854,1120) else "light",device_scale_factor=1.5 if w==1120 else 1)
        page.goto(guide.as_uri())
        assert page.locator('code').inner_text()==digest
        assert 'Shizuku' not in page.locator("body").text_content()
        assert '내 기기 전환 테스트' in page.locator("body").text_content()
        assert "빌드 5" in page.locator("header").text_content()
        assert "케이스 배터리 위젯 추가" in page.locator(".widget").inner_text()
        assert page.locator(".gallery figure:visible").count()==(1 if w<701 else 3)
        if w<701:
            for model in ('b3p','b3','b4'):
                page.locator(f'.select label[for={model}]').click()
                assert page.locator(f'.gallery .{model}').is_visible()
        if w==1120:
            page.locator("header").screenshot(path=str(root/'dist/AirBuds-1.0-beta.5-preview.png'))
        for detail in page.locator("details").all():
            if detail.get_attribute("open") is None: detail.locator("summary").click(timeout=3000)
        assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
        assert page.evaluate('[...document.images].every(im=>im.complete && im.naturalWidth>100)')
        assert page.locator('details[open]').count()==6
        page.evaluate("window.scrollTo(0,0)")
        page.screenshot(path=str(root/f'build/guide-{w}.png'))
        print("PASS offline",w,h)
        page.close()
    chrome.close()
