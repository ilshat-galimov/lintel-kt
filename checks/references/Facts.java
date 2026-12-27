// Facts of each source file from the real parsers: javac trees and Kotlin PSI. Independent of the Blood lexer.
import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.*;
import java.net.URI;
import java.nio.file.*;
import java.util.*;
import javax.tools.*;
import org.jetbrains.kotlin.cli.jvm.compiler.*;
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer;
import org.jetbrains.kotlin.com.intellij.psi.*;
import org.jetbrains.kotlin.com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.kotlin.config.*;
import org.jetbrains.kotlin.psi.*;

public class Facts {
    static PrintStream out;
    static void row(Object... f) { StringJoiner j = new StringJoiner("\t"); for (Object o : f) j.add(String.valueOf(o)); out.println(j); }

    public static void main(String[] a) throws Exception {
        out = new PrintStream(new BufferedOutputStream(new FileOutputStream(a[1]), 1 << 20), false, "UTF-8");
        List<String> java = new ArrayList<>(), kt = new ArrayList<>();
        for (String p : Files.readAllLines(Path.of(a[0]))) (p.endsWith(".java") ? java : kt).add(p);
        java(java); kotlin(kt); out.close();
    }

    static void java(List<String> paths) throws Exception {
        JavaCompiler c = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager fm = c.getStandardFileManager(null, null, null);
        for (int i = 0; i < paths.size(); i += 500) {
            int[] errors = {0};
            JavacTask t = (JavacTask) c.getTask(null, fm, d -> { if (d.getKind() == Diagnostic.Kind.ERROR) { errors[0]++; System.err.println(d); } },
                List.of("-proc:none"), null, fm.getJavaFileObjectsFromStrings(paths.subList(i, Math.min(paths.size(), i + 500))));
            SourcePositions pos = Trees.instance(t).getSourcePositions();
            for (CompilationUnitTree u : t.parse()) {
                String f = Path.of(u.getSourceFile().toUri()).toString(); LineMap lm = u.getLineMap();
                row("F", f, u.getPackageName() == null ? "" : u.getPackageName());
                for (ImportTree im : u.getImports()) {
                    String q = im.getQualifiedIdentifier().toString(); boolean star = q.endsWith(".*");
                    row("I", f, lm.getLineNumber(pos.getStartPosition(u, im)), star ? q.substring(0, q.length() - 2) : q, star ? 1 : 0, im.isStatic() ? 1 : 0, "");
                }
                for (Tree d : u.getTypeDecls()) if (d instanceof ClassTree k) row("D", f, k.getSimpleName());
                for (Tree d : u.getTypeDecls()) new TreeScanner<Void, Void>() {
                    long line(Tree x) { return lm.getLineNumber(pos.getStartPosition(u, x)); }
                    @Override public Void visitClass(ClassTree x, Void v) { row("L", f, x.getSimpleName()); return super.visitClass(x, v); }
                    @Override public Void visitTypeParameter(TypeParameterTree x, Void v) { row("L", f, x.getName()); return super.visitTypeParameter(x, v); }
                    @Override public Void visitIdentifier(IdentifierTree x, Void v) { row("U", f, line(x), x.getName()); return null; }
                    @Override public Void visitVariable(VariableTree x, Void v) { row("N", f, x.getName()); return super.visitVariable(x, v); }
                    @Override public Void visitMethod(MethodTree x, Void v) { row("N", f, x.getName()); return super.visitMethod(x, v); }
                    @Override public Void visitMemberSelect(MemberSelectTree x, Void v) {
                        String s = x.toString(); if (s.matches("[\\w$]+(\\.[\\w$]+)+")) row("Q", f, line(x), s);
                        return super.visitMemberSelect(x, v);
                    }
                }.scan(d, null);
            }
        }
    }

    static void kotlin(List<String> paths) throws Exception {
        System.setProperty("idea.home.path", System.getProperty("java.io.tmpdir"));
        CompilerConfiguration conf = new CompilerConfiguration();
        conf.put(CommonConfigurationKeys.MODULE_NAME, "x");
        conf.put(CommonConfigurationKeys.MESSAGE_COLLECTOR_KEY, org.jetbrains.kotlin.cli.common.messages.MessageCollector.Companion.getNONE());
        KotlinCoreEnvironment env = KotlinCoreEnvironment.createForProduction(Disposer.newDisposable(), conf, EnvironmentConfigFiles.JVM_CONFIG_FILES);
        PsiFileFactory pf = PsiFileFactory.getInstance(env.getProject());
        for (String p : paths) {
            String s = Files.readString(Path.of(p)).replace("\r\n", "\n");
            KtFile f = (KtFile) pf.createFileFromText("a.kt", org.jetbrains.kotlin.idea.KotlinLanguage.INSTANCE, s);
            if (PsiTreeUtil.hasErrorElements(f)) System.err.println("kotlin errors " + p);
            int[] nl = new int[s.length() + 2]; int l = 1; for (int i = 0; i < s.length(); i++) { nl[i] = l; if (s.charAt(i) == '\n') l++; } nl[s.length()] = l;
            row("F", p, f.getPackageFqName().asString());
            for (KtImportDirective im : f.getImportDirectives()) if (im.getImportedFqName() != null)
                row("I", p, nl[im.getTextRange().getStartOffset()], im.getImportedFqName().asString(), im.isAllUnder() ? 1 : 0, 0, im.getAliasName() == null ? "" : im.getAliasName());
            boolean facade = false;
            for (KtDeclaration d : f.getDeclarations()) {
                if (d instanceof KtNamedDeclaration n && n.getName() != null && !n.hasModifier(org.jetbrains.kotlin.lexer.KtTokens.PRIVATE_KEYWORD)) row("D", p, n.getName());
                if ((d instanceof KtNamedFunction || d instanceof KtProperty) && !((KtNamedDeclaration) d).hasModifier(org.jetbrains.kotlin.lexer.KtTokens.PRIVATE_KEYWORD)) facade = true;
            }
            String jn = null;
            for (KtAnnotationEntry e : f.getAnnotationEntries()) if (String.valueOf(e.getShortName()).equals("JvmName")) jn = e.getValueArguments().get(0).getArgumentExpression().getText().replace("\"", "");
            if (facade || jn != null) row("D", p, jn != null ? jn : Path.of(p).getFileName().toString().replace(".kt", "") + "Kt");
            f.accept(new KtTreeVisitorVoid() {
                @Override public void visitImportDirective(KtImportDirective x) {}
                @Override public void visitPackageDirective(KtPackageDirective x) {}
                @Override public void visitDeclaration(KtDeclaration x) {
                    if ((x instanceof KtClassOrObject || x instanceof KtTypeParameter || x instanceof KtTypeAlias) && ((KtNamedDeclaration) x).getName() != null) row("L", p, ((KtNamedDeclaration) x).getName());
                    if (x instanceof KtNamedDeclaration n && n.getName() != null) row("N", p, n.getName());
                    super.visitDeclaration(x);
                }
                @Override public void visitSimpleNameExpression(KtSimpleNameExpression x) {
                    PsiElement par = x.getParent(); String n = x.getReferencedName(); int line = nl[x.getTextRange().getStartOffset()];
                    boolean selector = false; PsiElement q = x;
                    if (x instanceof KtOperationReferenceExpression && !n.matches("\\w+")) { super.visitSimpleNameExpression(x); return; }
                    if (par instanceof KtCallExpression ce && ce.getCalleeExpression() == x) q = par;
                    if (q.getParent() instanceof KtQualifiedExpression qe && qe.getSelectorExpression() == q) selector = true;
                    if (par instanceof KtUserType ut && ut.getQualifier() != null) selector = true;
                    if (!selector) row("U", p, line, n); else row("S", p, line, n);
                    if (selector) {
                        PsiElement whole = par instanceof KtUserType ? par : q.getParent();
                        String t = whole.getText();
                        if (q != x) t = ((KtQualifiedExpression) whole).getReceiverExpression().getText() + "." + n;
                        else if (whole instanceof KtUserType ut) { StringBuilder b = new StringBuilder(n); for (KtUserType z = ut.getQualifier(); z != null; z = z.getQualifier()) b.insert(0, z.getReferencedName() + "."); t = b.toString(); }
                        t = t.replaceAll("\\s+", "").replace("`", "");
                        if (t.matches("[\\w$]+(\\.[\\w$]+)+")) row("Q", p, nl[whole.getTextRange().getStartOffset()], t);
                    }
                    super.visitSimpleNameExpression(x);
                }
            });
        }
    }
}
