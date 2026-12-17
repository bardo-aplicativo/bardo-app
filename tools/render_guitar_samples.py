"""Makes ui/src/webStrings/files/guitar_nylon.wav (8-bit mu-law WAV, all notes one after the other), the guitar notes of the reference track
(CLAUDE.md, section 18). Needs FluidSynth, numpy and FluidR3_GM.sf2 (Debian fluid-soundfont-gm, MIT).

    python3 tools/render_guitar_samples.py /usr/share/sounds/sf2/FluidR3_GM.sf2 out.wav
"""
import os, struct, subprocess, sys, tempfile, wave

import numpy as np

SAMPLE_RATE = 22050
FIRST_MIDI, LAST_MIDI, STEP = 40, 68, 2  # E2 to G#4, every two semitones
SECONDS = 2.0
PROGRAM = 24  # General MIDI "Acoustic Guitar (nylon)"


def vlq(n):
    out = [n & 0x7F]
    n >>= 7
    while n:
        out.insert(0, (n & 0x7F) | 0x80)
        n >>= 7
    return bytes(out)


def midi_file(note, path, tpq=480, hold=1.6):
    events = vlq(0) + b"\xff\x51\x03" + (500000).to_bytes(3, "big")
    events += vlq(0) + bytes([0xC0, PROGRAM]) + vlq(0) + bytes([0x90, note, 95])
    events += vlq(int(hold / 0.5 * tpq)) + bytes([0x80, note, 0]) + vlq(tpq) + b"\xff\x2f\x00"
    with open(path, "wb") as f:
        f.write(b"MThd" + struct.pack(">IHHH", 6, 0, 1, tpq) + b"MTrk" + struct.pack(">I", len(events)) + events)


def mu_law(x):
    y = np.sign(x) * np.log1p(255 * np.abs(x)) / np.log1p(255)
    return np.round((y + 1) / 2 * 255).astype(np.int32).clip(0, 255).astype(np.uint8)


def main(soundfont, out_path):
    n = int(SECONDS * SAMPLE_RATE)
    data = bytearray()
    with tempfile.TemporaryDirectory() as tmp:
        for note in range(FIRST_MIDI, LAST_MIDI + 1, STEP):
            mid, wav = os.path.join(tmp, "n.mid"), os.path.join(tmp, "n.wav")
            midi_file(note, mid)
            subprocess.run(["fluidsynth", "-q", "-n", "-i", "-R", "0", "-C", "0", "-g", "1.0",
                            "-r", str(SAMPLE_RATE), "-F", wav, soundfont, mid], check=True)
            w = wave.open(wav)
            x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).reshape(-1, w.getnchannels()).mean(1) / 32768
            start = int(np.argmax(np.abs(x) > 0.01 * np.abs(x).max()))
            x = x[start:start + n]
            x = np.pad(x, (0, n - len(x)))
            fade = int(0.3 * SAMPLE_RATE)
            x[-fade:] *= np.linspace(1, 0, fade)
            data += mu_law(x / np.abs(x).max() * 0.95).tobytes()
    fmt = struct.pack("<HHIIHHH", 7, 1, SAMPLE_RATE, SAMPLE_RATE, 1, 8, 0)  # 7 = mu-law
    body = b"WAVE" + b"fmt " + struct.pack("<I", len(fmt)) + fmt
    body += b"fact" + struct.pack("<II", 4, len(data)) + b"data" + struct.pack("<I", len(data)) + bytes(data)
    with open(out_path, "wb") as f:
        f.write(b"RIFF" + struct.pack("<I", len(body)) + body)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
