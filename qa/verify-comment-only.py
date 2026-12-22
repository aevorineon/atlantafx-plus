#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
"""核对注释本地化没有改动程序内容、换行或上游声明。"""
import json
import re
import sys
from pathlib import Path

LEX = re.compile(r'(?P<literal>"""(?:\\[\s\S]|(?!""")[\s\S])*"""|"(?:\\.|[^"\\])*"|\x27(?:\\.|[^\x27\\])*\x27)|(?P<comment>/\*[\s\S]*?\*/|//[^\r\n]*)')
XML = re.compile(r'<!--[\s\S]*?-->')
LEGAL = re.compile(
    r'copyright|SPDX|permission is hereby granted|licensed under|the mit license|software is provided|'
    r'released under the|all rights reserved|derived from the source|based on the source code', re.I
)
TAGS = re.compile(
    r'\{@[^{}]+\}|https?://[^<>\s)\]}]+|</?[A-Za-z][^<>]*>|&[\w#]+;|`[^`]+`|'
    r'@(?:param|throws|exception)\s+(?:<[^>]+>|[\w.$]+)|@(?:return|apiNote|implNote|implSpec|deprecated)\b'
)
BLOCK = re.compile(r'<(?:pre|code)\b[^>]*>[\s\S]*?</(?:pre|code)\s*>', re.I)
EMPTY = re.compile(r'^[ \t]*(?:\*|//+)?[ \t]*$')
CONTROL = re.compile(r'@(?:see|since|author|version|serial)\b|@formatter:|snippet_[0-9]+|@(?:module|var):')


def records(text, suffix):
    if suffix in ('.xml', '.fxml'):
        return list(XML.finditer(text))
    return [m for m in LEX.finditer(text) if m.lastgroup == 'comment'
        and not (suffix in ('.scss', '.sass', '.css') and m.group().startswith('//')
        and m.start() > 0 and text[m.start()-1] == ':')]


def material(text, comments):
    cursor = 0
    result = []
    for m in comments:
        result.append(text[cursor:m.start()])
        cursor = m.end()
    return result + [text[cursor:]]


def signature(comment):
    lines = comment.splitlines()
    return (TAGS.findall(comment), BLOCK.findall(comment),
        [(i, line) for i, line in enumerate(lines) if EMPTY.fullmatch(line)],
        [line for line in lines if CONTROL.search(line)],
        re.findall(r'\\u+[0-9a-fA-F]{4}', comment), re.findall(r'\r\n|\r|\n', comment))


def differences(before, after, suffix):
    if before!=after and suffix=='.java' and re.search(r'\\+u+00(?:22|27|2f|2a|5c|0a|0d)',before,re.I):
        return ['文件含可能改变 Java 词法边界的 Unicode 逃逸，保留原文'],0
    left, right = records(before, suffix), records(after, suffix)
    if material(before, left) != material(after, right) or len(left) != len(right):
        return ['程序内容／注释结构发生改变'], 0
    failures=[]
    changed=0
    for old,new in zip(left,right):
        if old.group()==new.group():
            continue
        changed+=1
        if LEGAL.search(old.group()) or signature(old.group())!=signature(new.group()):
            failures.append(f'{before.count(chr(10),0,old.start())+1}: 法定声明、引用、JavaDoc、逃逸或空行发生改变')
    return failures,changed


def main():
    snapshot,target=map(Path,sys.argv[1:3])
    errors=[];count=0;changed=0
    for path in snapshot.rglob('*'):
        rel=path.relative_to(snapshot)
        if not path.is_file() or path.suffix not in {'.java','.scss','.sass','.css','.xml','.fxml'}:
            continue
        if any(part in rel.parts for part in ('target','node_modules','.git')):
            continue
        try:
            before=path.read_bytes().decode('utf8')
            after=(target/rel).read_bytes().decode('utf8')
        except (UnicodeError,OSError) as error:
            errors.append(f'{rel}: {error}');continue
        count+=1
        fails,n=differences(before,after,path.suffix)
        changed+=n
        errors.extend(f'{rel}: {issue}' for issue in fails)
    print(json.dumps({'checked_files':count,'changed_comments':changed,'errors':errors},ensure_ascii=False,indent=2))
    return bool(errors)


if __name__=='__main__':
    raise SystemExit(main())
