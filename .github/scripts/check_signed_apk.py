#!/usr/bin/env python3
"""Checks that an APK is another, unsigned one, with a signature added and nothing else.

usage: check_signed_apk.py UNSIGNED SIGNED CERT_SHA256 [APKSIGNER]

Every byte of SIGNED has to be accounted for: copied from UNSIGNED as it is, part of the signature, or an
empty byte that aligns a file.
Exits with 0 when that holds and the signature is valid and made with the expected certificate.
"""
import re
import struct
import subprocess
import sys
from collections import namedtuple

EOCD = struct.Struct("<4s4H2IH")
CENTRAL = struct.Struct("<4s6H3I5H2I")
LOCAL = struct.Struct("<4s5H3I2H")
BLOCK_MAGIC = b"APK Sig Block 42"
V2, V3, V3_1, PADDING = 0x7109871A, 0xF05368C0, 0x1B93AD61, 0x42726577
ALIGNMENT_MARK, ALIGNMENTS = b"\x35\xd9", (4, 4096, 16384)
V1_FILES = re.compile(r"META-INF/(MANIFEST\.MF|[A-Z0-9_-]{1,8}\.(SF|RSA|EC|DSA))")

Entry = namedtuple("Entry", "name listed header extra data")


class Refused(Exception):
    pass


def need(condition, why):
    if not condition:
        raise Refused(why)


class Apk:
    """The parts of an APK: its files, a signing block if any, the central directory, the end record."""

    def __init__(self, path):
        with open(path, "rb") as f:
            self.data = data = f.read()
        need(len(data) > EOCD.size, f"{path}: not an APK")
        magic, disk, cd_disk, here, self.count, cd_size, cd_start, comment = EOCD.unpack(data[-EOCD.size:])
        need(magic == b"PK\5\6" and comment == 0, f"{path}: something follows the end of the archive")
        need(disk == cd_disk == 0 and here == self.count, f"{path}: split archive")
        need(cd_start + cd_size == len(data) - EOCD.size, f"{path}: the central directory is not where it should be")
        self.directory = data[cd_start:cd_start + cd_size]
        self.block, self.files_end = b"", cd_start
        if data[cd_start - 16:cd_start] == BLOCK_MAGIC:
            size = struct.unpack("<Q", data[cd_start - 24:cd_start - 16])[0]
            start = cd_start - size - 8
            need(start > 0 and data[start:start + 8] == struct.pack("<Q", size), f"{path}: broken signing block")
            self.block, self.files_end = data[start + 8:cd_start - 24], start

    def entries(self):
        """Every file of the APK in order. Refuses anything hidden between two of them."""
        found, listed, at = [], 0, 0
        while listed < len(self.directory):
            r = CENTRAL.unpack_from(self.directory, listed)
            need(r[0] == b"PK\1\2", "broken list of files")
            end = listed + CENTRAL.size + r[10] + r[11] + r[12]
            name = self.directory[listed + CENTRAL.size:listed + CENTRAL.size + r[10]]
            need(end <= len(self.directory) and name.isascii(), "broken list of files")
            need(r[16] == at, f"something hidden before {name.decode()}")
            header = LOCAL.unpack_from(self.data, at)
            body = at + LOCAL.size + header[9]
            need(header[0] == b"PK\3\4" and not header[2] & 8 and header[7] == r[8], f"{name.decode()}: unexpected header")
            need(self.data[at + LOCAL.size:body] == name, f"{name.decode()}: listed under another name")
            extra = self.data[body:body + header[10]]
            at = body + header[10] + r[8]
            need(at <= self.files_end, "broken list of files")
            found.append(Entry(
                name=name.decode(),
                # As listed, but for the last field: where the file starts.
                listed=self.directory[listed:listed + 42] + self.directory[listed + 46:end],
                header=header[:10],
                extra=extra,
                data=self.data[body + header[10]:at],
            ))
            listed = end
        need(len(found) == self.count, "the number of files is wrong")
        self.gap = self.data[at:self.files_end]
        return found

    def block_pairs(self):
        at = 0
        while at < len(self.block):
            size, kind = struct.unpack_from("<QI", self.block, at)
            need(4 <= size <= len(self.block) - at - 8, "broken signing block")
            yield kind, self.block[at + 12:at + 8 + size]
            at += 8 + size


def is_padding(extra):
    """Whether [extra] only aligns the file it precedes: zeros, after Android's own mark or not."""
    if extra[:2] == ALIGNMENT_MARK and len(extra) >= 6:
        size, alignment = struct.unpack_from("<2H", extra, 2)
        return size == len(extra) - 4 and alignment in ALIGNMENTS and not any(extra[6:])
    return not any(extra)


def compare(unsigned, signed):
    need(not unsigned.block, "the first APK is already signed")
    ours, theirs = unsigned.entries(), signed.entries()
    names = [e.name for e in ours]
    need(len(names) == len(set(names)), "the unsigned APK lists a file twice")
    need(not any(V1_FILES.fullmatch(n) for n in names), "the first APK is already signed")

    for before, after in zip(ours, theirs):
        need(before.name == after.name, f"{after.name} where {before.name} was expected")
        need(before.data == after.data, f"{after.name} was changed")
        need(before[:3] == after[:3], f"{after.name}: its description was changed")
        # Signing aligns the files again, which only changes the empty bytes before them.
        need(before.extra == after.extra or is_padding(before.extra) and is_padding(after.extra), f"{after.name}: something hidden in its header")
    need(len(theirs) >= len(ours), "files are missing")

    added = theirs[len(ours):]
    strangers = [e.name for e in added if not V1_FILES.fullmatch(e.name)]
    need(not strangers, "added besides the signature: " + ", ".join(strangers))
    kinds = {e.name.rsplit(".", 1)[-1] for e in added}
    need(not added or len(added) == len(kinds) == 3 and {"MF", "SF"} < kinds, "unexpected signature files")
    need(not any(e.extra for e in added), "something hidden in a signature file's header")
    need(len(signed.gap) < 4096 and not any(signed.gap), "something hidden before the signing block")

    pairs = list(signed.block_pairs())
    kinds = [k for k, _ in pairs]
    need(len(kinds) == len(set(kinds)), "the signing block holds something twice")
    for kind, value in pairs:
        need(kind in (V2, V3, V3_1, PADDING), f"the signing block holds something unknown (0x{kind:08x})")
        need(kind != PADDING or not any(value), "something hidden in the signing block's padding")


def check_signature(path, expected, apksigner):
    run = subprocess.run([apksigner, "verify", "--verbose", "--print-certs", path], capture_output=True, text=True)
    need(run.returncode == 0, "the signature is not valid")
    for scheme in ("v2", "v3"):
        need(re.search(rf"^Verified using {scheme} scheme .*: true$", run.stdout, re.M), f"not signed with scheme {scheme}")
    need(re.search(r"^Number of signers: 1$", run.stdout, re.M), "not signed by exactly one key")
    certs = set(re.findall(r"certificate SHA-256 digest: ([0-9a-f]{64})", run.stdout))
    need(certs == {expected}, "signed with another key: " + ", ".join(sorted(certs)))


def main():
    if len(sys.argv) not in (4, 5):
        sys.exit(__doc__)
    unsigned, signed, expected = sys.argv[1:4]
    try:
        compare(Apk(unsigned), Apk(signed))
        check_signature(signed, expected.replace(":", "").lower(), sys.argv[4] if len(sys.argv) == 5 else "apksigner")
    except (Refused, struct.error) as e:
        sys.exit(f"REFUSED: {e}")
    print("OK: only the signature was added, made with the expected key")


if __name__ == "__main__":
    main()
