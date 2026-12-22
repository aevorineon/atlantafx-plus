/* SPDX-License-Identifier: MIT */
package atlantafx.sampler.page;
public class PulsJavaSnippetLayoutProbe {
    public static void main(String[] args) {
        var dense="    for (int i=0; i<10; i++) { var phrase = \"literal; { [ // no formatting ] }\"; var escaped = '\\''; System.out.println(i+phrase); } // comment: ; }";
        var formatted=JavaSnippetLayout.format(dense);
        require(formatted.lines().count()>=4,"real line breaks");
        require(formatted.contains("for (int i=0; i<10; i++)"),"for separator");
        require(formatted.contains("\"literal; { [ // no formatting ] }\""),"string");
        require(formatted.contains("'\\''"),"character escape");
        require(formatted.contains("// comment: ; }"),"line comment");
        String text="var x = \"\"\"\n   " + "preserve token { ; // ".repeat(22) + "\n   \"\"\";\nint i = 14;";
        require(JavaSnippetLayout.format(text).equals(text),"text block");
        String escaped=new String(new char[]{'\\','u','0','0','4','1'}) + "a".repeat(120);
        require(JavaSnippetLayout.format(escaped).equals(escaped),"unicode escapes");
        String concise = "    var f=new Form(); f.setWidth(100); f.show(); // keep this note";
        require(JavaSnippetLayout.format(concise).equals(
            "    var f=new Form();\n    f.setWidth(100);\n    f.show(); // keep this note"), "short statements");
        String compactFor = "for (int i=0; i<5; i++) show(i); // note";
        require(JavaSnippetLayout.format(compactFor).equals(compactFor), "compact for with inline comment");
        String commented = "int n=1; /* marker */ n++;";
        require(JavaSnippetLayout.format(commented).equals(commented), "inline block comment");
        System.out.println(formatted);
        System.out.println("PULS_JAVA_FORMAT_PASS");
    }
    static void require(boolean ok,String reason){if(!ok) throw new AssertionError(reason);}
}
