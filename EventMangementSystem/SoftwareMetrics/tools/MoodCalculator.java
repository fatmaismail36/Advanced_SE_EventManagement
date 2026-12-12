import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Independent MOOD (Abreu) calculator for the Event Management System.
 *
 * This is a measurement tool only; it is NOT part of the application (it is
 * kept outside src/ and is not compiled into the product), so it may use
 * java.util.Map freely.
 *
 * Input:  a directory of compiled production classes and a class-level
 *         dependency file produced by the JDK's jdeps tool.
 * Output: a CSV with every metric, its numerator, denominator and the
 *         population it was computed over.
 *
 * Usage (from the project folder, project libraries on the class path):
 *   java -cp "SoftwareMetrics/tools;lib/*" MoodCalculator <classesDir> <jdeps-verbose-class.txt> <out.csv> <label>
 *
 * Counting rules (documented in MOOD_Validation_Report.md):
 *  - Population: every compiled production class except anonymous classes,
 *    lambda/synthetic classes. Named nested classes, enums, records and
 *    interfaces are included. Test classes and libraries are not in the
 *    class directory, so they are excluded.
 *  - Methods: declared methods, excluding constructors, static initialisers,
 *    synthetic and bridge methods (lambda bodies, accessors) and the
 *    compiler-generated enum methods values() and valueOf(String).
 *  - Attributes: declared fields excluding synthetic ones (this$0, $VALUES).
 *  - Visibility V(m) as defined by Abreu: public = 1, private = 0,
 *    package = (classes in the same package - 1) / (TC - 1),
 *    protected = (same package - 1 + subclasses in other packages) / (TC - 1).
 *    MHF = sum(1 - V(m)) / sum(Md). A simplified "private only" variant is
 *    also reported.
 *  - Inheritance (MIF, AIF): only from superclasses inside the population
 *    (system boundary). Inherited = non-private, non-static, accessible and
 *    not overridden / hidden in the class.
 *  - PF: Mo = declared non-static, non-private methods overriding a method of
 *    an ancestor; Mn = Md - Mo(all); DC = number of descendants in the
 *    population (interface implementers count as descendants).
 *    PF(system) counts only overrides of methods declared inside the
 *    population; PF(including external) also counts overrides of library
 *    methods (Object, Swing, java.rmi.Remote ...), which is what makes a
 *    value above 100 % possible.
 *  - CF: client(Ci, Cj) = Ci references Cj in bytecode (jdeps), Ci != Cj,
 *    neither is an ancestor of the other. Anonymous / lambda classes are
 *    folded into their enclosing named class. CF = sum / (TC^2 - TC).
 */
public final class MoodCalculator {

    private final List<Class<?>> population = new ArrayList<>();
    private final Set<String> names = new HashSet<>();
    private final Map<String, Class<?>> byName = new HashMap<>();

    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            System.err.println("usage: MoodCalculator <classesDir> <jdeps.txt> <out.csv> <label>");
            System.exit(2);
        }
        new MoodCalculator().run(Paths.get(args[0]), Paths.get(args[1]), Paths.get(args[2]), args[3]);
    }

    private void run(Path classesDir, Path depsFile, Path out, String label) throws Exception {
        URLClassLoader loader = new URLClassLoader(new URL[]{classesDir.toUri().toURL()},
                MoodCalculator.class.getClassLoader());
        List<String> all;
        try (Stream<Path> walk = Files.walk(classesDir)) {
            all = walk.filter(p -> p.toString().endsWith(".class"))
                    .map(p -> classesDir.relativize(p).toString().replace(File.separatorChar, '.'))
                    .map(s -> s.substring(0, s.length() - ".class".length()))
                    .sorted().collect(Collectors.toList());
        }
        int compiled = all.size();
        int anonymous = 0;
        int synthetic = 0;
        for (String n : all) {
            Class<?> c = Class.forName(n, false, loader);
            if (c.isSynthetic() || n.contains("$$Lambda")) {
                synthetic++;
                continue;
            }
            if (c.isAnonymousClass()) {
                anonymous++;
                continue;
            }
            population.add(c);
            names.add(c.getName());
            byName.put(c.getName(), c);
        }
        int tc = population.size();

        // ---------- descendants and package sizes
        Map<Class<?>, Set<Class<?>>> children = new HashMap<>();
        for (Class<?> c : population) {
            for (Class<?> p : directParents(c)) {
                if (names.contains(p.getName())) {
                    children.computeIfAbsent(p, k -> new HashSet<>()).add(c);
                }
            }
        }
        Map<String, Integer> packageSize = new HashMap<>();
        for (Class<?> c : population) {
            packageSize.merge(c.getPackageName(), 1, Integer::sum);
        }

        // ---------- MHF / AHF
        double mhfNum = 0, ahfNum = 0;
        int md = 0, ad = 0, privM = 0, privA = 0, publicM = 0, protM = 0, pkgM = 0;
        int publicA = 0, protA = 0, pkgA = 0;
        for (Class<?> c : population) {
            for (Method m : declaredMethods(c)) {
                md++;
                int mod = m.getModifiers();
                mhfNum += 1.0 - visibility(c, mod, tc, packageSize, children);
                if (Modifier.isPrivate(mod)) privM++;
                else if (Modifier.isPublic(mod) || c.isInterface()) publicM++;
                else if (Modifier.isProtected(mod)) protM++;
                else pkgM++;
            }
            for (Field f : declaredFields(c)) {
                ad++;
                int mod = f.getModifiers();
                ahfNum += 1.0 - visibility(c, mod, tc, packageSize, children);
                if (Modifier.isPrivate(mod)) privA++;
                else if (Modifier.isPublic(mod) || c.isInterface()) publicA++;
                else if (Modifier.isProtected(mod)) protA++;
                else pkgA++;
            }
        }

        // ---------- MIF / AIF (system boundary)
        int mi = 0, ai = 0;
        for (Class<?> c : population) {
            if (c.isInterface()) continue;
            Set<String> seen = new HashSet<>();
            for (Method m : declaredMethods(c)) seen.add(sig(m));
            Set<String> seenFields = new HashSet<>();
            for (Field f : declaredFields(c)) seenFields.add(f.getName());
            for (Class<?> s = c.getSuperclass(); s != null && names.contains(s.getName()); s = s.getSuperclass()) {
                for (Method m : declaredMethods(s)) {
                    int mod = m.getModifiers();
                    if (Modifier.isPrivate(mod) || Modifier.isStatic(mod)) continue;
                    if (!accessible(mod, s, c)) continue;
                    if (seen.add(sig(m))) mi++;
                }
                for (Field f : declaredFields(s)) {
                    int mod = f.getModifiers();
                    if (Modifier.isPrivate(mod) || Modifier.isStatic(mod)) continue;
                    if (!accessible(mod, s, c)) continue;
                    if (seenFields.add(f.getName())) ai++;
                }
            }
        }

        // ---------- PF
        int moSystem = 0, moAll = 0;
        long pfDen = 0;
        for (Class<?> c : population) {
            int mn = 0;
            for (Method m : declaredMethods(c)) {
                int mod = m.getModifiers();
                boolean candidate = !Modifier.isStatic(mod) && !Modifier.isPrivate(mod);
                int origin = candidate ? overrideOrigin(c, m) : 0;   // 0 none, 1 system, 2 external
                if (origin == 1) {
                    moSystem++;
                    moAll++;
                } else if (origin == 2) {
                    moAll++;
                } else {
                    mn++;
                }
            }
            pfDen += (long) mn * descendants(c, children).size();
        }

        // ---------- CF
        Map<String, Set<String>> clients = new HashMap<>();
        try (BufferedReader r = Files.newBufferedReader(depsFile, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                int arrow = line.indexOf("->");
                if (arrow < 0 || line.startsWith("classes")) continue;
                String from = line.substring(0, arrow).trim();
                String rest = line.substring(arrow + 2).trim();
                String to = rest.split("\\s+")[0];
                String a = fold(from);
                String b = fold(to);
                if (a == null || b == null || a.equals(b)) continue;
                clients.computeIfAbsent(a, k -> new TreeSet<>()).add(b);
            }
        }
        long cfNum = 0;
        for (Map.Entry<String, Set<String>> e : clients.entrySet()) {
            Class<?> ci = byName.get(e.getKey());
            for (String bj : e.getValue()) {
                Class<?> cj = byName.get(bj);
                if (isAncestor(cj, ci) || isAncestor(ci, cj)) continue;
                cfNum++;
            }
        }
        long cfDen = (long) tc * tc - tc;

        // ---------- report
        Map<String, String[]> rows = new LinkedHashMap<>();
        rows.put("MHF", row(mhfNum, md, "sum(1-V(m)) over declared methods / total declared methods"));
        rows.put("MHF_private_only", row(privM, md, "private methods / total declared methods (simplified variant)"));
        rows.put("AHF", row(ahfNum, ad, "sum(1-V(a)) over declared attributes / total declared attributes"));
        rows.put("AHF_private_only", row(privA, ad, "private attributes / total declared attributes (simplified variant)"));
        rows.put("MIF", row(mi, md + mi, "inherited methods / (declared + inherited) - project superclasses only"));
        rows.put("AIF", row(ai, ad + ai, "inherited attributes / (declared + inherited) - project superclasses only"));
        rows.put("CF", row(cfNum, cfDen, "non-inheritance client pairs / (TC^2 - TC)"));
        rows.put("PF_system", row(moSystem, pfDen, "overrides of project-declared methods / sum(Mn x DC)"));
        rows.put("PF_including_external", row(moAll, pfDen, "overrides incl. library methods / sum(Mn x DC) (can exceed 100%)"));

        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out, StandardCharsets.UTF_8))) {
            w.println("version,metric,value_percent,numerator,denominator,definition");
            for (Map.Entry<String, String[]> e : rows.entrySet()) {
                String[] v = e.getValue();
                w.println(label + "," + e.getKey() + "," + v[0] + "," + v[1] + "," + v[2] + ",\"" + v[3] + "\"");
            }
            w.println(label + ",population_TC," + tc + ",,,\"named production classes (compiled " + compiled
                    + ", anonymous excluded " + anonymous + ", synthetic excluded " + synthetic + ")\"");
            w.println(label + ",declared_methods," + md + ",,,\"public " + publicM + " / protected " + protM
                    + " / package " + pkgM + " / private " + privM + "\"");
            w.println(label + ",declared_attributes," + ad + ",,,\"public " + publicA + " / protected " + protA
                    + " / package " + pkgA + " / private " + privA + "\"");
        }
        System.out.println("MOOD " + label + ": TC=" + tc + " (compiled " + compiled + ")");
        for (Map.Entry<String, String[]> e : rows.entrySet()) {
            System.out.printf(Locale.ROOT, "  %-22s %8s%%  (%s / %s)%n", e.getKey(), e.getValue()[0],
                    e.getValue()[1], e.getValue()[2]);
        }
    }

    // ===================================================================== helpers

    private static String[] row(double num, double den, String def) {
        String pct = den == 0 ? "n/a" : String.format(Locale.ROOT, "%.4f", 100.0 * num / den);
        String n = num == Math.rint(num) ? String.valueOf((long) num) : String.format(Locale.ROOT, "%.4f", num);
        return new String[]{pct, n, String.valueOf((long) den), def};
    }

    private static List<Class<?>> directParents(Class<?> c) {
        List<Class<?>> p = new ArrayList<>();
        if (c.getSuperclass() != null) p.add(c.getSuperclass());
        p.addAll(Arrays.asList(c.getInterfaces()));
        return p;
    }

    private Set<Class<?>> descendants(Class<?> c, Map<Class<?>, Set<Class<?>>> children) {
        Set<Class<?>> out = new HashSet<>();
        Deque<Class<?>> todo = new ArrayDeque<>(children.getOrDefault(c, Set.of()));
        while (!todo.isEmpty()) {
            Class<?> d = todo.pop();
            if (out.add(d)) todo.addAll(children.getOrDefault(d, Set.of()));
        }
        return out;
    }

    private static boolean isAncestor(Class<?> maybeAncestor, Class<?> c) {
        return maybeAncestor != c && maybeAncestor.isAssignableFrom(c);
    }

    /** Folds anonymous / synthetic class names into the nearest named class of the population. */
    private String fold(String binaryName) {
        String n = binaryName;
        while (true) {
            if (names.contains(n)) return n;
            int d = n.lastIndexOf('$');
            if (d < 0) return null;
            n = n.substring(0, d);
        }
    }

    private static boolean generatedEnumMethod(Class<?> c, Method m) {
        if (!c.isEnum()) return false;
        return ("values".equals(m.getName()) && m.getParameterCount() == 0)
                || ("valueOf".equals(m.getName()) && m.getParameterCount() == 1
                && m.getParameterTypes()[0] == String.class);
    }

    private static List<Method> declaredMethods(Class<?> c) {
        List<Method> out = new ArrayList<>();
        for (Method m : c.getDeclaredMethods()) {
            if (m.isSynthetic() || m.isBridge() || generatedEnumMethod(c, m)) continue;
            out.add(m);
        }
        return out;
    }

    private static List<Field> declaredFields(Class<?> c) {
        List<Field> out = new ArrayList<>();
        for (Field f : c.getDeclaredFields()) {
            if (!f.isSynthetic()) out.add(f);
        }
        return out;
    }

    private static String sig(Method m) {
        return m.getName() + Arrays.toString(m.getParameterTypes());
    }

    private static boolean accessible(int mod, Class<?> owner, Class<?> user) {
        if (Modifier.isPublic(mod) || Modifier.isProtected(mod)) return true;
        return owner.getPackageName().equals(user.getPackageName());
    }

    private double visibility(Class<?> c, int mod, int tc, Map<String, Integer> packageSize,
                              Map<Class<?>, Set<Class<?>>> children) {
        if (tc <= 1) return 0;
        if (Modifier.isPublic(mod) || c.isInterface()) return 1.0;
        if (Modifier.isPrivate(mod)) return 0.0;
        int samePackage = packageSize.getOrDefault(c.getPackageName(), 1) - 1;
        if (Modifier.isProtected(mod)) {
            int outside = 0;
            for (Class<?> d : descendants(c, children)) {
                if (!d.getPackageName().equals(c.getPackageName())) outside++;
            }
            return (double) (samePackage + outside) / (tc - 1);
        }
        return (double) samePackage / (tc - 1);
    }

    /** 0 = overrides nothing, 1 = overrides a method declared in the population, 2 = only a library method. */
    private int overrideOrigin(Class<?> c, Method m) {
        boolean external = false;
        Deque<Class<?>> todo = new ArrayDeque<>(directParents(c));
        Set<Class<?>> visited = new HashSet<>();
        while (!todo.isEmpty()) {
            Class<?> a = todo.pop();
            if (!visited.add(a)) continue;
            try {
                Method base = a.getDeclaredMethod(m.getName(), m.getParameterTypes());
                int bm = base.getModifiers();
                if (!Modifier.isPrivate(bm) && !Modifier.isStatic(bm) && accessible(bm, a, c)) {
                    if (names.contains(a.getName())) return 1;
                    external = true;
                }
            } catch (NoSuchMethodException | NoClassDefFoundError ignored) {
                // keep searching the hierarchy
            }
            todo.addAll(directParents(a));
        }
        return external ? 2 : 0;
    }
}
