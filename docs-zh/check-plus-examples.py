from pathlib import Path
import re, subprocess, tempfile, sys
root=Path.cwd()
out=root/'docs-zh/guide/plus'
source_dir=root/'puls-controls/src/main/java/io/github/aevorineon/atlantafxpuls/controls'
def slug(name):
    return re.sub(r'(?<!^)(?=[A-Z])','-',name).lower()
files=[p for p in sorted(source_dir.glob('*.java')) if re.search(r'^public (?:abstract |final |sealed )?(?:class|enum|record|interface)\b',p.read_text(encoding='utf-8'),re.M)]
index=(out/'index.md').read_text(encoding='utf-8')
missing=[f.stem for f in files if ('('+slug(f.stem)+'.md)') not in index]
assert not missing,missing
for page in out.glob('*.md'):
    for ref in re.findall(r'\]\(([^()#]+\.md)(?:#[^)]*)?\)',page.read_text(encoding='utf-8')):
        if '://' not in ref:
            assert (page.parent/ref).is_file(),(page.name,ref)
print(f'PLUS_MANIFEST_PASS {len(files)} public top-level declarations / index and local links')
names=[
    (slug(f.stem), re.search(r'\x60\x60\x60java\n([\s\S]*?)\x60\x60\x60',(out/(slug(f.stem)+'.md')).read_text(encoding='utf-8')).group(1))
    for f in files
]
imports="""import io.github.aevorineon.atlantafxpuls.controls.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.math.BigDecimal;
import java.util.*;
import javafx.util.Duration;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.geometry.*;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.stage.Window;
"""
inputs='StackPane host, Button anchor, Scene scene, Image image, Window owner'
parts=[imports,'public class PlusDocumentationSmoke {\n']
for name,code in names:
    params=inputs
    if 'amountColumn' in code:
        params+=', TableView<String> table, TableColumn<String, String> amountColumn'
    parts.append(f'  static void {name.replace("-","_")}({params}) {{\n{code}\n  }}\n')
parts.append('}\n')
with tempfile.TemporaryDirectory(prefix='puls-doc-smoke-') as dest:
    path=Path(dest)/'PlusDocumentationSmoke.java'
    path.write_text(''.join(parts),encoding='utf-8')
    subprocess.run([sys.argv[1],'-encoding','UTF-8','--release','25','-cp',sys.argv[2],'-d',dest,str(path)],check=True)
print(f'PLUS_SNIPPETS_PASS {len(names)} compiling JavaFX 27 / JDK 25')
