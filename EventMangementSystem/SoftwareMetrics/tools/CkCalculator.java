import java.io.File;
import java.io.PrintWriter;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.attribute.ExceptionsAttribute;
import java.lang.classfile.instruction.ExceptionCatch;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.NewMultiArrayInstruction;
import java.lang.classfile.instruction.NewObjectInstruction;
import java.lang.classfile.instruction.NewReferenceArrayInstruction;
import java.lang.classfile.instruction.TypeCheckInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.lang.reflect.AccessFlag;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Independent implementation of the CKJM (Spinellis) metric definitions on
 * Java 24 bytecode, using the JDK 24 Class-File API (java.lang.classfile).
 *
 * Why: the ckjm-1.8.jar kept in SoftwareMetrics bundles BCEL 5.1, which
 * cannot read Java 24 class files ("Invalid byte tag in constant pool: 18",
 * i.e. invokedynamic), and the CKJM Extended jar used for the baseline is not
 * on this computer. This tool applies the same counting rules to BOTH
 * versions of the project, and its baseline output was validated against
 * the original CKJM Extended results (see METRICS_ANALYSIS.md).
 *
 * Measurement tool only - not part of the application.
 *
 * Usage: java -cp "SoftwareMetrics/tools;lib/*" CkCalculator <classesDir> <out.txt>
 *
 * Rules (as in ckjm):
 *  WMC  number of methods (every method has complexity 1), incl. constructors,
 *       static initialisers, synthetic methods (lambda bodies).
 *  DIT  number of superclasses up to and including java.lang.Object.
 *  NOC  number of analysed classes whose direct superclass is this class.
 *  CBO  number of distinct non-JDK classes coupled in either direction
 *       (efferent union afferent). Coupling sources: superclass, interfaces,
 *       field types, method argument / return / declared exception types,
 *       types used by field instructions (owner and type), invocations
 *       (owner, argument and return types), new / anewarray / checkcast /
 *       instanceof and catch types. JDK = java.*, javax.*, org.omg.*,
 *       org.w3c.dom.*, org.xml.sax.*.
 *  RFC  own methods plus distinct invoked methods (owner.name(args)).
 *  LCOM pairs of methods sharing no own field minus pairs sharing one (min 0).
 *  Ca / Ce  afferent / efferent non-JDK couplings.  NPM  public methods.
 *  Compatibility: as CKJM Extended (BCEL), the call-site name of every
 *  invokedynamic is counted as a coupled class (CBO / Ce); run with
 *  -Dck.compat=false for the corrected values. Interfaces have DIT 1.
 */
public final class CkCalculator {

    private static final class M {
        String name;
        int wmc, dit, noc, npm;
        final Set<String> efferent = new TreeSet<>();
        final Set<String> afferent = new TreeSet<>();
        final Set<String> response = new TreeSet<>();
        final List<Set<String>> fieldUse = new ArrayList<>();
        int lcom;
    }

    private final Map<String, M> metrics = new LinkedHashMap<>();
    /** -Dck.compat=false turns the invokedynamic artefact off (corrected CBO / Ce). */
    private static final boolean COMPAT_INDY = !"false".equals(System.getProperty("ck.compat"));

    public static void main(String[] args) throws Exception {
        new CkCalculator().run(Paths.get(args[0]), Paths.get(args[1]));
    }

    private static boolean isJdk(String c) {
        return c.startsWith("java.") || c.startsWith("javax.") || c.startsWith("org.omg.")
                || c.startsWith("org.w3c.dom.") || c.startsWith("org.xml.sax.");
    }

    private static String name(ClassDesc d) {
        while (d.isArray()) d = d.componentType();
        if (d.isPrimitive()) return null;
        String s = d.descriptorString();
        return s.substring(1, s.length() - 1).replace('/', '.');
    }

    private static String args(MethodTypeDesc t) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.parameterCount(); i++) {
            if (i > 0) b.append(',');
            b.append(t.parameterType(i).descriptorString());
        }
        return b.toString();
    }

    private void couple(M m, String other) {
        if (other == null || isJdk(other) || other.equals(m.name)) return;
        m.efferent.add(other);
    }

    private void couple(M m, ClassDesc d) {
        couple(m, name(d));
    }

    private void run(Path dir, Path out) throws Exception {
        List<Path> files;
        try (Stream<Path> w = Files.walk(dir)) {
            files = w.filter(p -> p.toString().endsWith(".class")).sorted().collect(Collectors.toList());
        }
        URLClassLoader loader = new URLClassLoader(new URL[]{dir.toUri().toURL()}, CkCalculator.class.getClassLoader());
        Map<String, String> superOf = new HashMap<>();
        for (Path f : files) {
            ClassModel cm = ClassFile.of().parse(Files.readAllBytes(f));
            M m = new M();
            m.name = cm.thisClass().asInternalName().replace('/', '.');
            metrics.put(m.name, m);
            String sup = cm.superclass().map(c -> c.asInternalName().replace('/', '.')).orElse(null);
            superOf.put(m.name, sup);
            couple(m, sup);
            cm.interfaces().forEach(i -> couple(m, i.asInternalName().replace('/', '.')));
            for (FieldModel fm : cm.fields()) couple(m, fm.fieldTypeSymbol());
            for (MethodModel mm : cm.methods()) {
                m.wmc++;
                if (mm.flags().has(AccessFlag.PUBLIC)) m.npm++;
                MethodTypeDesc t = mm.methodTypeSymbol();
                couple(m, t.returnType());
                for (int i = 0; i < t.parameterCount(); i++) couple(m, t.parameterType(i));
                mm.findAttribute(Attributes.exceptions()).ifPresent((ExceptionsAttribute ea) ->
                        ea.exceptions().forEach(e -> couple(m, e.asInternalName().replace('/', '.'))));
                m.response.add(m.name + "." + mm.methodName().stringValue() + "(" + args(t) + ")");
                Set<String> used = new TreeSet<>();
                m.fieldUse.add(used);
                CodeModel code = mm.code().orElse(null);
                if (code == null) continue;
                for (CodeElement e : code) {
                    if (e instanceof InvokeInstruction ii) {
                        MethodTypeDesc it = ii.typeSymbol();
                        String owner = ii.owner().asInternalName().replace('/', '.');
                        if (owner.startsWith("[")) owner = name(ClassDesc.ofDescriptor(ii.owner().asInternalName()));
                        couple(m, owner);
                        couple(m, it.returnType());
                        for (int i = 0; i < it.parameterCount(); i++) couple(m, it.parameterType(i));
                        m.response.add(owner + "." + ii.name().stringValue() + "(" + args(it) + ")");
                    } else if (e instanceof InvokeDynamicInstruction di) {
                        MethodTypeDesc it = di.typeSymbol();
                        couple(m, it.returnType());
                        for (int i = 0; i < it.parameterCount(); i++) couple(m, it.parameterType(i));
                        m.response.add("java.lang.Object." + di.name().stringValue() + "(" + args(it) + ")");
                        // CKJM Extended (BCEL) compatibility: the call-site NAME of an invokedynamic
                        // (toString, run, accept ...) is registered as a coupled "class". This is a
                        // tool artefact; it is replicated so results stay comparable with the baseline.
                        if (COMPAT_INDY) couple(m, di.name().stringValue());
                    } else if (e instanceof FieldInstruction fi) {
                        String owner = fi.owner().asInternalName().replace('/', '.');
                        if (owner.equals(m.name)) used.add(fi.name().stringValue());
                        couple(m, owner);
                        couple(m, fi.typeSymbol());
                    } else if (e instanceof NewObjectInstruction ni) {
                        couple(m, ni.className().asInternalName().replace('/', '.'));
                    } else if (e instanceof NewReferenceArrayInstruction na) {
                        couple(m, na.componentType().asSymbol());
                    } else if (e instanceof NewMultiArrayInstruction nm) {
                        couple(m, nm.arrayType().asSymbol());
                    } else if (e instanceof TypeCheckInstruction tc) {
                        couple(m, tc.type().asSymbol());
                    } else if (e instanceof ExceptionCatch ec) {
                        ec.catchType().ifPresent(c -> couple(m, c.asInternalName().replace('/', '.')));
                    }
                }
            }
            int lcom = 0;
            for (int i = 0; i < m.fieldUse.size(); i++) {
                for (int j = i + 1; j < m.fieldUse.size(); j++) {
                    Set<String> inter = new TreeSet<>(m.fieldUse.get(i));
                    inter.retainAll(m.fieldUse.get(j));
                    lcom += inter.isEmpty() ? 1 : -1;
                }
            }
            m.lcom = Math.max(lcom, 0);
            int dit = 0;
            if (cm.flags().has(AccessFlag.INTERFACE)) {
                dit = 1;   // as BCEL: an interface's superclass is java.lang.Object
            } else try {
                for (Class<?> c = Class.forName(m.name, false, loader).getSuperclass(); c != null; c = c.getSuperclass()) dit++;
            } catch (Throwable ignored) {
                dit = -1;
            }
            m.dit = dit;
        }
        for (M m : metrics.values()) {
            for (String e : m.efferent) {
                M other = metrics.get(e);
                if (other != null) other.afferent.add(m.name);
            }
            String sup = superOf.get(m.name);
            if (sup != null && metrics.containsKey(sup)) metrics.get(sup).noc++;
        }
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out, StandardCharsets.UTF_8))) {
            w.println("# class WMC DIT NOC CBO RFC LCOM Ca Ce NPM");
            for (M m : metrics.values()) {
                Set<String> cbo = new TreeSet<>(m.efferent);
                cbo.addAll(m.afferent);
                w.println(m.name + " " + m.wmc + " " + m.dit + " " + m.noc + " " + cbo.size() + " "
                        + m.response.size() + " " + m.lcom + " " + m.afferent.size() + " " + m.efferent.size() + " " + m.npm);
            }
        }
        System.out.println("CK metrics for " + metrics.size() + " classes written to " + out);
    }
}
