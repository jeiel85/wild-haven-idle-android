# 스토어 그림

올릴 묶음은 [`play-console-current/`](play-console-current/)에 있습니다. `screenshots/`와 `v0.6.*-device-shots/`는 예전 판의 기록입니다.

## 다시 만들기

```bash
bash tools/desk/desk.sh build            # 게임의 그리기 코드를 PC용으로 묶는다
bash tools/desk/desk.sh run head icon 2048 fox_001 .75 .33 .9 1.5 8.2 .1 3 2.6
python store-graphics/icons.py           # 런처, 스토어 512, 소개 페이지 아이콘
bash store-graphics/scenes.sh            # 기능 그래픽과 스크린샷의 장면
# 커밋해 올리면 CI의 ScreenGalleryTest가 장면 위에 실제 화면을 얹는다(산출물 screens)
gh run download <실행 번호> -n screens -D build/screens
python store-graphics/screenshots.py     # 1080×1920 스크린샷과 기능 그래픽
```

Play의 조건: 아이콘 512×512, 기능 그래픽 1024×500(투명 없음), 휴대전화 스크린샷 2~8장. 스크린샷에는 실제 앱 화면만 씁니다.
