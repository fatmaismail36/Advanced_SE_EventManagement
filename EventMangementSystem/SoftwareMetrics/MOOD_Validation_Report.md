# MOOD Validation Report

**Project:** Event Management System (Java 24, NetBeans 25)
**Versions measured:** baseline commit `ab6f08b` ("before") and branch `refactor/software-quality` ("after")
**Date:** 12 December 2026

## 1. Why a validation was needed

The baseline MOOD values came from the IntelliJ **MetricsTree** plugin (screenshot in the coursework evidence):

| Metric | MetricsTree (before) | Why it is suspicious |
|---|---:|---|
| MHF | 0.0000 % | The code has 1,052 private methods (34 % of all declared methods). Under any definition of MHF, private methods are hidden, so 0 % is impossible. |
| AHF | 0.0000 % | 2,297 of 2,622 declared attributes (87.6 %) are private. 0 % is impossible. |
| MIF | 4.3941 % | Plausible. |
| AIF | 67.0217 % | Inside the project's own class hierarchy only 15 attributes are inherited at all (out of more than 2,600). A value of 67 % cannot come from the project's own hierarchy. |
| CF | 2.6885 % | Plausible. |
| PF | 123.1911 % | MOOD defines PF as a ratio of actual to *possible* overrides, so it cannot exceed 100 %. |

These raw plugin values are **kept unchanged** as evidence in `MOOD_Before.csv`. They were not clamped, normalised or edited.

## 2. Investigation of the plugin result

| Question | Finding |
|---|---|
| Plugin version and configuration | The plugin ran in IntelliJ on a teammate's computer. Its version and settings were not exported with the results and the plugin is not installed here, so they cannot be checked directly. |
| Production vs test sources | Unknown for the plugin. The independent calculation measures production classes only (`src/`). |
| External libraries | The pattern of values suggests library superclasses were partly included: a diagnostic variant that counts attributes inherited from Swing/AWT superclasses moves AIF from 0.57 % to 24.2 %, and MIF to 85.1 % (see `data/mood_diagnostic_variants.txt`). The plugin's MIF (4.39 %) is close to the project-only value (3.69 %), so its method and attribute counts appear to use **different populations**. |
| Generated / synthetic classes | The bytecode has 516 classes, of which 276 are anonymous classes (mostly NetBeans GUI listeners) and 2 are synthetic. Whether a tool counts them changes TC by a factor of two. |
| Inherited Swing members | 61 GUI classes extend `JFrame`/`JPanel`/`JDialog`. Counting their inherited members swamps the project's own members (diagnostic MIF 85 %). |
| Overridden vs overloaded methods | The independent tool matches name and parameter types exactly, so overloads are not counted as overrides. |
| Interface implementation | Counting interface implementations as overrides in the numerator while counting only class inheritance in the denominator gives PF = **292 %** (diagnostic variant). This mismatch explains a PF above 100 %. |
| Visibility | A 0 % hiding factor means no member was treated as hidden. This is consistent with visibility being read as "visible" for every member, e.g. a PSI incompatibility with Java 24 or a tool defect. It cannot be confirmed without the plugin's source and version. |
| Java 24 compatibility | The project uses records, switch expressions and `invokedynamic`. Older analysis libraries fail on Java 24 class files: the bundled `ckjm-1.8.jar` does too (BCEL 5.1: *"Invalid byte tag in constant pool: 18"*). |

**Conclusion:** the plugin's MHF, AHF, AIF and PF values are measurement artefacts and do not describe the code's encapsulation, inheritance or polymorphism. They are not used to draw conclusions about the design.

## 3. Independent calculation

Tool: `SoftwareMetrics/tools/MoodCalculator.java`. It uses reflection over the compiled production bytecode for members, visibility and hierarchy, and `jdeps -verbose:class` from JDK 24 for class-to-class references.

### 3.1 Measured population

| | Before | After |
|---|---:|---|
| Compiled production classes | 516 | 525 |
| Anonymous classes excluded | 276 | 276 |
| Synthetic classes excluded | 2 | 2 |
| **TC (named classes measured)** | **238** | **247** |
| Declared methods (public / protected / package / private) | 3,058 (1,894 / 39 / 73 / 1,052) | 3,063 (1,896 / 39 / 85 / 1,043) |
| Declared attributes (public / protected / package / private) | 2,622 (194 / 5 / 126 / 2,297) | 2,627 (202 / 4 / 130 / 2,291) |

Test classes and libraries are excluded because they are not in the production class directory. Named nested classes, enums, records and interfaces are included.

### 3.2 Counting rules

* **Methods:** declared methods excluding constructors, static initialisers, synthetic and bridge methods (lambda bodies), and the compiler-generated enum methods `values()` / `valueOf(String)`.
* **Attributes:** declared fields excluding synthetic fields (`this$0`, `$VALUES`).
* **Visibility V(m)** (Abreu): public = 1; private = 0; package = (classes in the same package − 1)/(TC − 1); protected = (same package − 1 + subclasses in other packages)/(TC − 1). Interface members are public.
* **Inheritance (MIF, AIF):** system boundary = project superclasses only. Inherited = non-private, non-static, accessible and not overridden/hidden.
* **PF:** Mo = declared non-static, non-private methods that override an ancestor's method; Mn = Md − Mo; DC = descendants in the population (interface implementers count). `PF_system` counts only overrides of project-declared methods. `PF_including_external` also counts overrides of library methods (`Object.toString`, Swing listeners …).
* **CF:** client(Ci, Cj) when Ci references Cj in bytecode, Ci ≠ Cj and neither is an ancestor of the other. Anonymous classes are folded into their enclosing class.

### 3.3 Formulas, numerators and denominators

| Metric | Formula | Before (num / den) | Before | After (num / den) | After |
|---|---|---:|---:|---:|---:|
| MHF | Σ(1 − V(m)) / ΣMd | 1140.68 / 3058 | **37.30 %** | 1146.93 / 3063 | **37.44 %** |
| MHF (private only) | private / ΣMd | 1052 / 3058 | 34.40 % | 1043 / 3063 | 34.05 % |
| AHF | Σ(1 − V(a)) / ΣAd | 2412.65 / 2622 | **92.02 %** | 2410.54 / 2627 | **91.76 %** |
| AHF (private only) | private / ΣAd | 2297 / 2622 | 87.60 % | 2291 / 2627 | 87.21 % |
| MIF | ΣMi / Σ(Md + Mi) | 117 / 3175 | **3.69 %** | 117 / 3180 | **3.68 %** |
| AIF | ΣAi / Σ(Ad + Ai) | 15 / 2637 | **0.57 %** | 12 / 2639 | **0.45 %** |
| CF | Σ client / (TC² − TC) | 1245 / 56406 | **2.21 %** | 1240 / 60762 | **2.04 %** |
| PF (system) | ΣMo / Σ(Mn × DC) | 346 / 487 | **71.05 %** | 359 / 500 | **71.80 %** |
| PF (incl. external) | ΣMo_all / Σ(Mn × DC) | 400 / 487 | 82.14 % | 413 / 500 | 82.60 % |

### 3.4 Interpretation of the changes

| Metric | Change | Why |
|---|---|---|
| MHF | +0.14 pts | The extracted package-private classes (`SimulatedPaymentGateway`, `AuditLogExporter`, `CheckInDocumentMapper`) add 12 package-private methods. Under Abreu's weighting each is about 90 % hidden, because package visibility reaches only the few classes of the same package out of the other 246. 9 former private helpers became package-private, so the private-only variant drops by 9 methods while the weighted MHF rises slightly. |
| AHF | −0.26 pts | 8 new `public static final` constants (`RemoteServiceNames`, `RefundGateway.REFUND_FAILED`) are visible by definition. 7 private fields went with deleted dead code (`InProcessEndpoints`, the test mode of `EventOperationsContext`). No mutable field became more visible. |
| AIF | 15 → 12 inherited attributes | `SuspiciousScanHandler.nextHandler` changed from protected to private. Subclasses never used it, and only `setNext()`, which rejects loops, may now link handlers. This is a real encapsulation gain that *lowers* AIF, which shows why AIF should not be maximised. |
| CF | 2.21 % → 2.04 % | 5 fewer non-inheritance client pairs while TC grew. Concrete couplings were replaced by interfaces, and duplicated helpers were consolidated. |
| PF | +0.75 pts | New interfaces implemented by existing classes (`TicketInventoryManager`, `CancellationManager`, `BookingHistoryService`, `ResourceAllocator`, `PaymentProcessor`) add real polymorphic overrides. No artificial hierarchy was added. |
| MIF | ≈ 0 | No inheritance was added or removed; composition was preferred. |

## 4. Comparability

* The MetricsTree values and the independent values come from **different tools with different populations and definitions**. They must not be compared with each other.
* Before-and-after comparisons use **only** the independent calculation, with identical rules and class-inclusion policy for both versions.
* MetricsTree was not re-run on the refactored code because the IntelliJ plugin is not available in this environment. `MOOD_After.csv` marks this as **UNAVAILABLE**. If the team re-runs it, its raw output should be added next to the independent values, not in place of them.

## 5. Reproducing the numbers

```
javac -d out/tools SoftwareMetrics/tools/MoodCalculator.java
jdeps -verbose:class -filter:none <classes> > jdeps.txt
java -cp "out/tools;lib/*" MoodCalculator <classes> jdeps.txt mood.csv after
```

`<classes>` is the compiled production output: NetBeans `build/classes`, or `javac -d` of `src/` with the jars in `lib/` on the class path.
