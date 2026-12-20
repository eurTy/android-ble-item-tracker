"""Read-only consistency check for the R0.2 FPC and Android handoff (Python 3.9+)."""
from hashlib import sha256
import json
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "outputs" / "01a20e41-3e7d-7de1-a8d6-4b550d967e1a"
PROCESS = ROOT / "process"
PROJECT = "Android-BLE-Tracker-R0.2-FPC"


def check(ok, name):
    if not ok:
        raise ValueError(f"Inconsistent or incomplete handoff: {name}")


def read_json(path):
    return json.loads(path.read_bytes())


def digest(value):
    return sha256(value).hexdigest()


def verify(path, expected):
    check(digest(path.read_bytes()) == expected, path)


def verify_list(data, read):
    entries = {}
    for line in data.decode("utf-8-sig").splitlines():
        expected, name = line.split("  ", 1)
        check(name not in entries and digest(read(name)) == expected, name)
        entries[name] = expected
    return entries


def verify_project(folder):
    meta = read_json(folder / (folder.name + ".eprj3"))
    check(meta["format"] == "folder" and meta["name"] == folder.name, folder)
    for relative in ("pcb/PCB1.epcb2", "sch/Schematic1/P1.esch2", "sch/Schematic1/Schematic1.ecfg"):
        check((folder / relative).stat().st_size > 0, folder / relative)
    check((folder / "sch/Schematic1/Schematic1.evar").is_file(), folder)


def verify_revision(stage, source, suffix, net_digest):
    folder = OUT / stage
    record = PROCESS / ("2026-12-13-R02-FPC" + suffix)
    verify_project(source)
    for name, value in read_json(record / "manufacturing-files.json").items():
        verify((folder if name == "Tracker-R0.2.net" else record) / name, value)
    verify(folder / "Tracker-R0.2.net", net_digest)
    dfm = read_json(record / "jlc-dfm.json")
    verify(folder / dfm["name"], dfm["sha256"])
    with ZipFile(folder / dfm["name"]) as gerber:
        check(gerber.testzip() is None, dfm["name"])
    if stage != "R02-FPC-DFM":
        delivery = read_json(record / "delivery.json")
        check(delivery["gerber"] == dfm["sha256"], record)
        verify(OUT / delivery["file"], delivery["sha256"])
        entries = verify_list((folder / "SHA256SUMS.txt").read_bytes(), lambda n: (folder / n).read_bytes())
        with ZipFile(OUT / delivery["file"]) as package:
            names = {stage + "/" + item for item in [*entries, "SHA256SUMS.txt"]}
            check(set(package.namelist()) == names, delivery["file"])
            for name in names:
                check(package.read(name) == (OUT / name).read_bytes(), name)
        for item in (folder / PROJECT).rglob("*"):
            if item.is_file():
                check(item.read_bytes() == (source / item.relative_to(folder / PROJECT)).read_bytes(), item)
    print(f"OK  {stage}  {dfm['sha256'][:12]}")


def main():
    app = OUT / "R02-Android"
    evidence = read_json(PROCESS / "2026-12-13-R02-Android" / "verification.json")
    for field in ("input_netlist", "apk"):
        entry = evidence[field]
        verify(ROOT / entry["file"], entry["sha256"])
    verify_list((app / "SHA256SUMS.txt").read_bytes(), lambda n: (app / n).read_bytes())
    with ZipFile(app / "R02-Android-Lab.zip") as lab:
        entries = verify_list(lab.read("SHA256SUMS.txt"), lab.read)
        check(set(lab.namelist()) == set(entries) | {"SHA256SUMS.txt"}, "R02-Android-Lab.zip")
        for name in entries:
            if name != "README.md":  # The standalone bundle has its own introduction.
                verify(ROOT / name, entries[name])
    with ZipFile(ROOT / evidence["apk"]["file"]) as apk:
        check(apk.testzip() is None, "APK")
    print("OK  Android lab, APK, protocol, firmware, netlist and test records")
    hardware = ROOT / "hardware"
    for stage, source, suffix in [
        ("R02-FPC-checked", hardware, ""),
        ("R02-FPC-DFM", hardware / "R0.2-DFM", "-DFM"),
        ("R02-FPC-DFM-final", hardware / "R0.2-DFM-final", "-DFM-final"),
    ]:
        verify_revision(stage, source / PROJECT, suffix, evidence["input_netlist"]["sha256"])
    for version in ("R0", "R1"):
        verify_project(PROCESS / "2026-11-28-R1" / "hardware" / ("Android-BLE-Tracker-" + version))
    print("OK  historical R0/R1 project folders")


if __name__ == "__main__":
    main()
