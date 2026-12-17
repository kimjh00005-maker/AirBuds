"""Bundle Android screenshots and setup instructions in one offline file."""
from base64 import b64encode
from hashlib import sha256
from pathlib import Path
root=Path(__file__).resolve().parent.parent
label='AirBuds-1.0-beta.5'
apk=root/'dist'/f'{label}.apk'
def pic(n,alt):
    path,=(root/'build/runtime/output').glob(f'{n:02}-*.png')
    return f'<img alt="{alt}" src="data:image/png;base64,{b64encode(path.read_bytes()).decode()}">'
doc='''<!doctype html><html lang="ko"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>AirBuds 1.0 베타 · 빌드 5 · 설치와 사용법</title>
<style>
:root{color-scheme:light;--bg:#f2f3f6;--panel:#fff;--ink:#16181e;--low:#565c67;--line:#e5e7eb;--active:#1356cd;--pale:#eaf1ff;--surface:#e5e8ee}
@media(prefers-color-scheme:dark){:root{color-scheme:dark;--bg:#08090b;--panel:#191a1e;--ink:#f4f5f7;--low:#b3b7c1;--line:#31333a;--active:#97bcff;--pale:#203252;--surface:#25282f}}
*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--ink);font:15px/1.6 system-ui,sans-serif;letter-spacing:-.018em;word-break:keep-all;overflow-wrap:anywhere}
main{margin:auto;max-width:1080px;padding:0 clamp(13px,4.8vw,30px) 32px}header{padding:24px 28px;margin-inline:-28px}
.brand,.logo,.widget{display:flex;align-items:center;gap:10px}.brand{justify-content:space-between}.brand span{font-size:13px;font-weight:650;color:var(--active)}
.logo{font-size:23px;font-weight:750;letter-spacing:-.04em}svg{width:35px;height:35px}
h1,h2,p,figure{margin:0}h1,h2{letter-spacing:-.04em;line-height:1.35}h1{font-size:clamp(24px,4.4vw,34px);margin:20px 0 4px}
h2{font-size:21px;margin-bottom:6px}p,small,footer,li{color:var(--low)}b{color:var(--ink)}small,footer{font-size:13px}
.gallery,.screens{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:22px;margin:20px 0 10px}
.gallery figure{min-width:0}.gallery img{margin:auto;border:1px solid var(--line);box-shadow:0 4px 18px #0507200d}
img{display:block;width:100%;max-width:312px;border-radius:24px;margin:10px auto 0}
figcaption{display:block;font-size:15px;font-weight:700;text-align:center;margin:9px 0 2px}
.select,header input{display:none}article,details,.widget,.guide{background:var(--panel);border-radius:24px;padding:20px}
.screens{gap:14px}article{display:flex;flex-direction:column;gap:8px}article img{margin:auto auto 0;border:1px solid var(--line)}
article h2{font-size:18px}article p{font-size:14px;margin-bottom:8px}i{font-weight:700;font-size:14px;color:var(--active);font-style:normal}
.guide{margin-top:8px}.guide p{margin:7px 0 0}.settings{display:grid;grid-template-columns:minmax(0,1fr) 280px;gap:24px}
.settings img{margin:12px auto}.widget{gap:20px;margin-top:12px}.widget img{max-width:150px;margin:0;flex:none;border-radius:20px;border:1px solid var(--line)}
.widget strong{font-size:18px}.widget p{font-size:14px}details{margin:12px 0}summary{font-size:17px;font-weight:700;cursor:pointer}
details p{margin-top:12px}details img{max-width:780px;margin:16px auto 4px;border:1px solid var(--line)}
ul{padding-left:22px}li{margin:10px 0}.setup{margin:26px 4px 0}footer{padding:12px 6px}code{word-break:break-all}
@media(max-width:700px){.screens,.settings{grid-template-columns:1fr}.widget{flex-direction:column;gap:12px;align-items:flex-start}
header{padding:15px 0;margin-inline:0}.select{display:flex;gap:3px;border-radius:28px;background:var(--surface);padding:4px;margin-top:16px}
.select label{border-radius:24px;cursor:pointer;text-align:center;font-size:13px;flex:1;font-weight:650;color:var(--low);padding:9px 0}
header input{display:block;position:absolute;opacity:0;width:1px;height:1px}
header input:focus-visible~.select{outline:2px solid var(--active)}
.gallery{display:block;margin:16px 0 10px}.gallery figure{display:none}.gallery figcaption{display:none}
#b4:checked~.gallery .b4,#b3p:checked~.gallery .b3p,#b3:checked~.gallery .b3{display:block}
#b4:checked~.select [for=b4],#b3p:checked~.select [for=b3p],#b3:checked~.select [for=b3]{background:var(--panel);color:var(--ink)}
article,details,.guide,.widget{padding:18px}h1{text-wrap:balance}.settings{gap:0}.settings img{max-width:294px}.brand span{font-size:12px}
}
</style><main><header>
<div class="brand"><div class="logo"><svg viewBox="0 0 24 24" fill="none" stroke-width="2.2" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true"><rect width="24" height="24" rx="8" fill="#3044cc"/><path d="M4 17.3 10.2 6.6 16.5 17.3" stroke="white"/><path d="M9 17.3 11.4 13.2M16.2 7 20.3 14.2" stroke="#7ff0d2"/></svg>AirBuds</div><span>1.0 베타　·　빌드 5</span></div>
<h1>한쪽을 빼면 잠시 멈추고, 다시 끼면 이어서</h1>
<p>기본 모드에서는 양쪽을 모두 빼면 다시 껴도 음악이 멈춰 있어요. 스피커 전환은 처음엔 꺼져 있어요.</p>'''
screens=[('b4',41,'간편 설정'),('b3p',20,'다크 모드'),('b3',33,'세부 조절')]
for index,(name,n,title) in enumerate(screens):
    doc+=f'<input type="radio" id="{name}" name="screens"'+(' checked' if index==0 else '')+'>'
doc+='<div class="select">'+''.join(f'<label for="{k}">{title}</label>' for k,n,title in screens)+'</div><div class="gallery">'
for name,n,title in screens:
    doc+=f'<figure class="{name}">'+pic(n,title)+f'<figcaption>{title}</figcaption></figure>'
doc+='''</div><small>Android 모의 화면입니다. 배터리와 시각은 예시이며, 다크 모드 예시에서는 스피커 전환을 직접 켰어요.</small></header>
<section class="guide"><h2>설치하기</h2>
<p>휴대폰에서 <b>AirBuds-1.0-beta.5.apk</b>를 열고 설치 또는 업데이트를 누르세요. 기존 빌드 4를 쓰고 있다면 업데이트 전에 착용 감지를 끄고 미디어 출력을 버즈로 돌려두세요. 별도 PC나 개발자 옵션은 필요 없어요.</p>
<p>버즈4 프로가 기본 대상이에요. 버즈3와 3 프로는 실험 기능이며, 버즈3 FE는 지원 대상에 포함되지 않아요.</p></section>
<div class="setup"><h2>처음 연결하기</h2><p>설치 후에는 착용 감지와 스피커 전환이 꺼져 있어요. 설정은 언제든 오른쪽 위 물음표에서 바꿀 수 있어요.</p></div><div class="screens">'''
for n,title,body in [
    (1,'버즈 연결','블루투스에서 기본 이름으로 버즈를 연결하세요. 다른 착용 자동화 앱을 쓰고 있다면 먼저 꺼 주세요.'),
    (2,'권한 선택','주변 기기를 허용하세요. 음악 제어를 쓰려면 알림 접근에서 AirBuds를 허용하세요. 상태 알림은 선택 사항이에요.'),
    (3,'착용 확인','권한을 준 뒤 아래의 착용 감지 켜기를 누르세요. 한 번씩 뺐다 껴서 좌우 표시를 확인한 뒤 작은 음량으로 시험하세요.')]:
    doc+=f'<article><i>0{n}</i><div><h2>{title}</h2><p>{body}</p></div>'+pic(n,title)+'</article>'
doc+='''</div><details open><summary>재생 방식 고르기</summary><div class="settings"><div>
<p><b>간편 설정 → 재생 방식</b>에서 원하는 동작을 선택하세요. 아래 설명은 일시정지와 이어 재생이 모두 켜진 상태를 기준으로 해요.</p>
<ul><li><b>기본</b>은 한쪽을 뺐다 끼면 이어 들어요. 양쪽을 다 뺐다면 직접 재생해 주세요.</li>
<li><b>한쪽 듣기</b>를 고르면 한쪽을 빼도 음악은 계속 나와요. 마지막 버즈를 빼면 멈추고 한쪽을 다시 끼면 재생해요.</li>
<li><b>이어 듣기</b>를 고르면 한쪽만 빼도 멈춰요. 양쪽을 뺀 뒤에도 한쪽만 다시 끼면 이어 들어요.</li></ul>
<p><b>세부 조절 → 착용과 재생 설정</b>에서 한쪽과 양쪽의 동작을 각각 고를 수 있어요. 이어 듣는 시간은 2분, 10분, 제한 없음 중에서 선택하세요. 기본은 10분이에요.</p>
<p>AirBuds가 멈춘 음악만 자동으로 재생해요. 직접 곡이나 재생 위치를 바꿨거나 다른 앱이 재생 중이라면 이전 곡을 틀지 않아요. 버즈가 먼저 음악을 멈추는 경우에는 버즈의 착용 감지 설정도 확인하세요.</p>
</div>'''+pic(32,'착용과 재생 설정')+'''</div></details>
<details open><summary>스피커 전환 확인하기</summary>
<p>Android 15 이상에서 <b>착용 감지를 끄고</b> 음악과 통화를 멈춘 뒤 양쪽 음량을 낮춰 주세요. 미디어 출력에서 연결한 버즈 하나만 선택하세요.</p>
<p><b>세부 조절 → 내 기기 전환 테스트</b>를 누르세요. 시험음을 틀지 않고 스피커로 바꿨다가 원래 버즈로 돌아오는지 확인해요. 테스트 도중에는 재생하거나 화면을 닫지 마세요.</p>
<p>결과를 확인하고 착용 감지를 다시 켜세요. 원하는 경우에만 <b>둘 다 빼면 스피커로</b>를 켜세요. 양쪽을 빼고 음악이 멈춘 후 새로 트는 소리는 주변에도 들릴 수 있어요. 새 영상을 재생하다가 한쪽을 끼면 이전 음악을 틀지 않고 출력만 버즈로 돌려요.</p>
<p>통화 중이거나 음악이 계속 나올 때는 스피커 전환을 보류해요. 실제 소리는 작은 음량으로 확인하세요. 복귀하지 않으면 빠른 설정 → 미디어 출력에서 버즈를 선택하세요. 삼성 기기와 펌웨어에 따라 자동 전환이 제한될 수 있어요.</p></details>
<div class="widget">'''+pic(26,'케이스 배터리 위젯')+'''<div><strong>홈 화면에서 케이스 잔량 보기</strong><p>설정 및 도움말에서 케이스 배터리 위젯 추가를 누르세요. 추가 창이 뜨지 않으면 홈 화면의 빈 곳을 길게 눌러 위젯 → AirBuds를 선택하세요.</p></div></div>
<details><summary>배터리 잔량이 미확인으로 나올 때</summary>
<p>주변 기기를 허용하고 버즈를 연결하세요. 앱을 열어 둔 채 한쪽 버즈를 케이스에 넣고 뚜껑을 열어 보세요. 간편 설정의 충전 케이스 → 다시 확인을 눌러 보세요.</p>
<p>앱이 화면에 보이거나 착용 감지 자동화가 켜져 있을 때 새 잔량을 받아요. 위젯은 마지막 기록을 표시해요. 기기에서 값을 보내기 전에는 미확인으로 표시해요. 뚜껑을 닫으면 마지막 값과 실제 잔량이 달라질 수 있어요. 표시되는 시각은 앱에서 마지막으로 값을 읽은 때예요.</p></details>
<details><summary>지원 환경과 권한</summary>
<p>Android 12에서는 착용 감지와 일시정지를 지원해요. 이어 재생은 Android 13 이상, 기본 미디어 자동 전환은 Android 15 이상에서 지원해요. 스피커 전환을 꺼도 자동 일시정지와 이어 재생을 쓸 수 있어요.</p>
<p>알림 접근을 허용하면 시스템상 알림 내용을 볼 수 있어요. AirBuds는 이 권한을 미디어 제어에 사용하고 알림 본문을 저장하거나 전송하지 않아요. 인터넷 권한은 요청하지 않아요. 물음표에서 알림 접근을 다시 누르면 해제할 수 있어요.</p></details>
<details><summary>Apple Music과 분리 앱 사운드</summary>
<p>세부 조절에서 버즈 버튼으로 재생을 켜고 Sound Assistant의 즐겨찾는 미디어 앱에서 AirBuds · Apple Music을 선택하세요. 앱이 닫힌 뒤 마지막 대기열을 다시 여는 기능은 따로 켤 수 있어요.</p>
<p>지정한 앱만 스피커로 전환하려면 삼성 분리 앱 사운드를 지원해야 해요. 기본 미디어 전환과 동시에 쓸 수 없어요. 착용 감지는 하단 버튼이나 상태 알림에서 끄세요. Apple Music 버튼은 독립적으로 동작해요.</p></details>
<details><summary>폴드 펼친 화면과 다크 모드</summary>
<p>오른쪽 위 물음표를 누르고 화면 모드에서 시스템, 라이트, 다크를 선택하세요. 폴드를 펼치면 화면 너비와 글자 크기에 따라 두 열로 나뉘어요.</p>'''+pic(36,'폴드에서 간편 설정')+pic(37,'폴드에서 세부 조절')+'''</details>'''
doc+='<footer>실기기에서 착용 신호와 실제 소리 전환은 확인이 필요합니다.<br>패키지 · kr.hiddentech.airbuds<br>APK SHA-256 · <code>'+sha256(apk.read_bytes()).hexdigest()+'</code></footer></main></html>'
(root/'dist'/f'{label}-guide.html').write_text(doc)
