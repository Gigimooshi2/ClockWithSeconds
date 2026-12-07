"""Makes the two bell sounds from scratch (no recordings): each is a sum of decaying partials.

Every partial is a slightly detuned pair, which gives the slow shimmer a struck bell has, and a
few milliseconds of filtered noise at the start stand in for the clapper's knock.
"""
import numpy as np, wave, sys
SR = 44100
OUT = '/home/claude/clockwithseconds/poojabell/src/main/res/raw/'

def bell(prime, ratios, amps, decays, seconds, split, knock, seed):
    rng = np.random.default_rng(seed)
    t = np.arange(int(SR * seconds)) / SR
    y = np.zeros_like(t)
    for r, a, d in zip(ratios, amps, decays):
        f = prime * r
        if f > SR * 0.45: continue
        for sign in (-1, 1):
            ph = rng.uniform(0, 2 * np.pi)
            y += 0.5 * a * np.exp(-t / d) * np.sin(2 * np.pi * f * (1 + sign * split) * t + ph)
    # clapper knock: short band-limited noise
    n = int(SR * 0.006)
    noise = rng.normal(0, 1, n) * np.hanning(2 * n)[n:]
    y[:n] += knock * np.convolve(noise, np.ones(4) / 4, mode='same')
    # soft start (no click) and a fade to silence at the end
    a = int(SR * 0.0015); y[:a] *= np.linspace(0, 1, a)
    e = int(SR * 0.25); y[-e:] *= np.linspace(1, 0, e) ** 2
    return y / np.max(np.abs(y)) * 0.89

def save(name, y):
    with wave.open(OUT + name, 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((y * 32767).astype('<i2').tobytes())

# Small brass hand bell (ghanti): bright, rings for about two seconds.
hand = bell(2480, [0.5, 1, 1.2, 1.5, 2, 2.5, 3, 4], [0.25, 1, 0.45, 0.35, 0.6, 0.25, 0.3, 0.15],
            [1.1, 0.9, 0.7, 0.6, 0.45, 0.35, 0.3, 0.2], 2.6, 0.0015, 0.5, 1)
# Hanging temple bell (ghanta): deep, with the classic bell overtone series, rings for six seconds.
temple = bell(520, [0.5, 1, 1.183, 1.506, 2, 2.514, 2.662, 3.011, 4.166, 5.433, 6.796, 8.215],
              [0.5, 1, 0.6, 0.35, 0.8, 0.25, 0.3, 0.25, 0.2, 0.12, 0.08, 0.05],
              [5, 4, 3, 2.2, 2, 1.4, 1.3, 1.1, 0.8, 0.6, 0.45, 0.35], 6.0, 0.001, 0.35, 2)
save('bell_hand.wav', hand); save('bell_temple.wav', temple)

if __name__ == '__main__':
    for name, y in (('hand', hand), ('temple', temple)):
        spec = np.abs(np.fft.rfft(y[:SR])); freqs = np.fft.rfftfreq(SR, 1 / SR)
        top = sorted(freqs[np.argsort(spec)[-200:]].round(-1))
        peaks = sorted(set(int(f) for f in top))
        rms = [float(np.sqrt(np.mean(y[int(SR * a):int(SR * (a + 0.1))] ** 2))) for a in (0, 0.5, 1, 2)]
        print(name, 'peak', round(float(np.max(np.abs(y))), 2), 'loudness at 0/0.5/1/2 s', [round(r, 3) for r in rms],
              'strongest', peaks[:3], '...', peaks[-3:], 'len', round(len(y) / SR, 1))
