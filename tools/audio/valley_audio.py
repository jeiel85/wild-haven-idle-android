"""골짜기의 소리를 만든다. 녹음이나 표본 없이 모두 셈으로 낸 소리다. 쓰는 법: python valley_audio.py <res/raw 폴더>
되풀이되는 셋(water, day, night)은 끝과 처음이 이어지도록 고리 위에서 셈한다."""
import os, subprocess, sys, wave
import numpy as np
SR = 44100; rng = np.random.default_rng(7)
def band(x, lo, hi, soft=.35):
    """주파수 칸에서 걸러 고리가 이어진 채로 남긴다."""
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR) + 1e-6; g = 1 / (1 + (lo / f) ** (2 / soft)) / (1 + (f / hi) ** (2 / soft)); return np.fft.irfft(X * g, len(x))
def slow(n, per, lo, hi):
    """고리 안에서 천천히 오르내리는 굴곡."""
    k = max(2, int(n / SR / per)); p = rng.uniform(0, 1, k); x = np.arange(n) / n * k; i = x.astype(int); u = x - i; u = u * u * (3 - 2 * u); return lo + (hi - lo) * (p[i % k] * (1 - u) + p[(i + 1) % k] * u)
def put(out, x, at, gain=1.):
    i = (int(at * SR) + np.arange(len(x))) % len(out); np.add.at(out, i, x * gain)
def tail(x, d=.9, wet=.35):
    n = int(d * SR); ir = rng.normal(size=n) * np.exp(-np.arange(n) / SR * 5.5 / d); ir = band(ir, 300, 5200); ir /= np.sqrt((ir ** 2).sum()); y = np.zeros(len(x) + n); y[:len(x)] = x; m = len(y) + n; w = np.fft.irfft(np.fft.rfft(y, m) * np.fft.rfft(ir, m), m)[:len(y)]; return y + w * wet
def tone(f, amp): return np.sin(2 * np.pi * np.cumsum(f) / SR) * amp
def water(sec=14):
    n = sec * SR; out = []
    for s in range(2):
        x = band(rng.normal(size=n), 380, 1500) * slow(n, .7, .7, 1) + band(rng.normal(size=n), 1600, 5200) * .28 * slow(n, .35, .3, 1) + band(rng.normal(size=n), 90, 320) * .8
        x /= np.abs(x).max()
        for _ in range(150):  # 물방울이 또르르 구르는 소리
            d = rng.uniform(.03, .10); t = np.arange(int(d * SR)) / SR; f = rng.uniform(420, 1500); put(x, tone(f * (1 + rng.uniform(.2, .9) * t / d), np.sin(np.pi * t / d) ** 2), rng.uniform(0, sec), rng.uniform(.03, .15))
        out.append(x)
    return np.stack(out, 1)
def song(kind):
    """작은 새의 노래 한 마디. 네 가지 버릇이 있다."""
    parts = []
    def note(f0, f1, d, a=1., wob=0., rate=0.): t = np.arange(int(d * SR)) / SR; f = f0 + (f1 - f0) * (t / d) + wob * np.sin(2 * np.pi * rate * t); parts.append(tone(f, np.sin(np.pi * np.minimum(1, t / d)) ** .8 * a))
    def rest(d): parts.append(np.zeros(int(d * SR)))
    b = rng.uniform(.94, 1.06)
    if kind == 0:
        for _ in range(rng.integers(2, 5)): note(5200 * b, 3900 * b, .09); rest(.06); note(4300 * b, 4500 * b, .12, .8); rest(.13)
    elif kind == 1:
        note(2900 * b, 3100 * b, .28, .7); rest(.05); note(3500 * b, 3300 * b, .2, .8); rest(.03); note(3300 * b, 2700 * b, .55, .9, 90, 24)
    elif kind == 2:
        for i in range(rng.integers(5, 10)): note((4700 - i * 130) * b, (3600 - i * 90) * b, .055, 1 - i * .07); rest(.045)
    else:
        note(1180 * b, 1150 * b, .22, .9); rest(.10); note(900 * b, 880 * b, .34, .9)
    return tail(np.concatenate(parts), 1.1, .5)
def day(sec=24):
    n = sec * SR; air = np.stack([band(rng.normal(size=n), 160, 900) * slow(n, 3, .25, 1) for _ in range(2)], 1); air /= np.abs(air).max(); out = air * .30
    for s in np.sort(rng.uniform(0, sec, 15)):
        k = rng.choice([0, 0, 1, 1, 2, 2, 3]); x = song(k); pan = rng.uniform(.15, .85); g = rng.uniform(.10, .42) * (.8 if k == 3 else 1)
        for c in range(2): put(out[:, c], x, s + (c * .0006), g * np.sqrt(pan if c else 1 - pan))
    return out
def night(sec=20):
    n = sec * SR; t = np.arange(n) / SR; out = np.stack([band(rng.normal(size=n), 120, 600) * slow(n, 4, .3, 1) for _ in range(2)], 1); out = out / np.abs(out).max() * .22
    for i in range(6):  # 풀벌레. 저마다 다른 높이와 박자로 운다.
        f = [3950, 4320, 4700, 5150, 3600, 5600][i]; f = round(f * sec) / sec; rate = round([2.6, 3.4, 4.1, 2.1, 1.4, 5.0][i] * sec) / sec; pulse = round(rate * [9, 8, 7, 12, 16, 6][i] * sec) / sec; ph = rng.uniform(0, 6)
        gate = np.clip(np.sin(2 * np.pi * rate * t + ph) * 3, 0, 1); x = np.sin(2 * np.pi * f * t) * gate * (.5 + .5 * np.sin(2 * np.pi * pulse * t)) * slow(n, 5, .2, 1); pan = [.2, .8, .5, .1, .9, .6][i]; g = [.075, .065, .05, .04, .05, .025][i]
        out[:, 0] += x * g * np.sqrt(1 - pan); out[:, 1] += x * g * np.sqrt(pan)
    for s, f in ((3.2, 0), (11.7, 0), (4.0, 1), (12.5, 1)):  # 멀리서 우는 올빼미
        d = .42 if f == 0 else .75; u = np.arange(int(d * SR)) / SR; x = tail(tone(np.full(len(u), 392.) - 26 * (u / d) ** 2, np.sin(np.pi * u / d) ** .7), 1.8, .8); put(out[:, 0], x, s, .05); put(out[:, 1], x, s, .09)
    return out
def breeze():
    d = .9; n = int(d * SR); u = np.linspace(0, 1, n); x = band(rng.normal(size=n), 350, 1900) * np.sin(np.pi * u ** .6) ** 2; y = band(rng.normal(size=n), 2500, 7000) * np.sin(np.pi * u ** .8) ** 3 * .35; return tail((x / np.abs(x).max() + y / max(1e-6, np.abs(y).max()) * .3), .5, .25)
def shutter():
    def click(f, d): n = int(d * SR); e = np.exp(-np.arange(n) / SR / (d * .18)); return (band(rng.normal(size=n), f * .6, f * 1.8) * 2.2 + np.sin(2 * np.pi * f * np.arange(n) / SR) * .5) * e
    x = np.zeros(int(.34 * SR)); a = click(1500, .06); b = click(900, .09); x[:len(a)] += a; i = int(.11 * SR); x[i:i + len(b)] += b * .9; n = int(.5 * SR); c = sum(np.sin(2 * np.pi * f * np.arange(n) / SR) * np.exp(-np.arange(n) / SR / .13) for f in (1318, 1976)) * .22; y = np.zeros(int(.8 * SR)); y[:len(x)] += x / np.abs(x).max(); j = int(.16 * SR); y[j:j + n] += c; return tail(y, .5, .25)
def save(name, x, out, peak, q):
    x = np.asarray(x); x = x / np.abs(x).max() * peak; x = x if x.ndim == 2 else x[:, None]; w = os.path.join(out, f'wh_{name}.wav')
    with wave.open(w, 'wb') as h: h.setnchannels(x.shape[1]); h.setsampwidth(2); h.setframerate(SR); h.writeframes((x * 32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', str(q), w[:-3] + 'ogg'], check=True); os.remove(w); rms = np.sqrt((x ** 2).mean()); print(f'{name:8s} {len(x) / SR:5.1f}s {os.path.getsize(w[:-3] + "ogg") // 1024:4d}KB 크기 {20 * np.log10(rms):.1f}dB')
if __name__ == '__main__':
    o = sys.argv[1]; save('water', water(), o, .55, 1); save('day', day(), o, .7, 1); save('night', night(), o, .6, 1); save('breeze', breeze(), o, .5, 3); save('shutter', shutter(), o, .7, 4)
