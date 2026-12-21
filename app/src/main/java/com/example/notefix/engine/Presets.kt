package com.example.notefix.engine

data class NotePreset(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val content: String,
)

object NotePresets {
    val ALL: List<NotePreset> = listOf(
        NotePreset(
            id = "capsule-guide",
            label = "Capsule Guide (Screenshot)",
            shortLabel = "Capsule Guide",
            description = "Exact pharmaceutical capsules example from your NotebookLM note.",
            content = """
# Capsule Manufacturing Guide

- **Fill Weight Calculation:** Computed based on the powder's tapped bulk density \(g/mL\) multiplied by the capsule body volume [19]: \
[\text{Fill Capacity (mg)} = \text{Tapped Density (g/mL)} \times \text{Capsule Volume (mL)} \times 1000\]

| Capsule Size | Empty Weight (mg) | Fill Capacity at \(0.6\text{ g/mL}\) | Fill Capacity at \(0.8\text{ g/mL}\) | Fill Capacity at \(1.0\text{ g/mL}\) | Fill Capacity at \(1.2\text{ g/mL}\) |
| --- | --- | --- | --- | --- | --- |
| **0** | \(96 \pm 6\) | 408 mg | 544 mg | 680 mg | 816 mg |
| **1** | \(76 \pm 5\) | 300 mg | 400 mg | 500 mg | 600 mg |
| **2** | \(61 \pm 4\) | 222 mg | 296 mg | 370 mg | 444 mg |
| **3** | \(48 \pm 3\) | 180 mg | 240 mg | 300 mg | 380 mg |

Note: Typical capsule moisture content stays between \(13\%\) and \(16\%\) at \(20^\circ\text{C} - 25^\circ\text{C}\) [20].
            """.trimIndent(),
        ),
        NotePreset(
            id = "gelatin-shells",
            label = "Gelatin Shells",
            shortLabel = "Gelatin Shells",
            description = "Nested bullet lists, H3/H4 headings, mixed fractions, and double-escaped delimiters.",
            content = """
### **2. Production of Hard Gelatin Capsule Shells**

#### **A. Raw Materials & Shell Composition**
* **Gelatin**: Derived by irreversible hydrolytic extraction of animal collagen (hide portions, pork skin, bones).
  * **Type A Gelatin**: Derived from acid-treated precursors; exhibits an isoelectric point near **pH 9**.
  * **Type B Gelatin**: Derived from alkali-treated precursors; exhibits an isoelectric point near **pH 4.7**.
  * **Blends**: Hard capsules typically use a blend of high-Bloom **bone gelatin** (imparts film toughness and firmness) and **pork skin gelatin** (imparts plasticity and clarity, reducing cloudiness).
* **Gelatin Specifications**:
  * **Bloom (Gel Strength)**: Measures cohesive molecular cross-linking strength. Tested on a \\(6\frac{2}{3}\%\\) gel at 10°C for 17 hours; ranges from **150 to 250 g** for capsule manufacture. Higher Bloom strength increases physical stability.
  * **Viscosity**: Measured on a 6% solution at 60°C; ranges between **25 and 45 millipoise** (typically standardized to tight ranges such as \\(38 \pm 2\text{ millipoise}\\)). Controls film thickness during manufacturing.
  * **Iron Content**: Must be kept below **15 ppm** to prevent color interactions with FD&C dyes or phenolic active compounds.
* **Additional Shell Components**:
  * **Water**: Functions as a structural component, maintained at **12% to 15%** in finished empty shells.
  * **Colorants & Opacifiers**: FD&C/D&C water-soluble dyes, certified lakes, and **titanium dioxide** (\\(0.2\%\text{ to }1.2\%\\)) as an opacifier.
  * **Preservatives & Flavorings**: Methylparaben/propylparaben (\\(0.2\%\\), 4:1 ratio) as antimicrobial preservatives; ethyl vanillin (\\(0.1\%\\)) or essential oils (up to \\(2\%\\)) for flavor/odor.
            """.trimIndent(),
        ),
        NotePreset(
            id = "greek-kinetics",
            label = "Greek & Kinetics",
            shortLabel = "Greek & Kinetics",
            description = "Pharmacokinetics note with Greek letters, fractions, bold fonts, and equilibrium arrows.",
            content = """
# Drug Kinetics & Stability

- **Elimination Half-Life:** For first-order kinetics, concentration decays proportionally to the rate constant \(k_e\) [4]:
\[t_{1/2} = \frac{\ln 2}{k_e} \approx \frac{0.693}{k_e}\]

- **Bioavailability (\(\alpha\) vs \(\beta\) Phase):** Plasma peak \(\mathbf{C}_{max}\) is measured in \(\mu\text{g/mL}\), while free energy change follows \(\Delta G = \Delta H - T\Delta S\).
- **Reversible Binding:** \(\text{D} + \text{P} \rightleftharpoons \text{DP}\) where \(K_d \leq 10^{-6}\text{ mol}\cdot\text{L}^{-1}\).

| Parameter | Symbol | Typical Unit | Reference Range |
| --- | --- | --- | --- |
| Clearance | \(CL\) | \(\text{mL}\cdot\text{min}^{-1}\) | \(80 \pm 15\) |
| Wavelength | \(\lambda_{max}\) | \(\text{nm}\) | \(254 - 280\) |
| Viscosity | \(\eta\) | \(\text{mPa}\cdot\text{s}\) | \(0.89 \pm 0.02\) |
            """.trimIndent(),
        ),
        NotePreset(
            id = "stats-formulas",
            label = "Statistics & Symbols",
            shortLabel = "Statistics",
            description = "Sample standard deviation, Greek parameters, accents, and significance thresholds.",
            content = """
# Statistical Summary

- **Sample Standard Deviation:** Computed across \(n\) observations with sample mean \(\bar{x}\) [7]:
\[\sigma = \sqrt{\frac{\sum_{i=1}^{n}(x_i - \bar{x})^2}{n - 1}}\]

- **Hypothesis Testing:** Reject \(H_0\) when \(p \leq \alpha\) (typically \(\alpha = 0.05\)). For categorical data, evaluate \(\chi^2\) against \(\nu = k - 1\) degrees of freedom.
- **Effect Size:** Confidence interval \(\hat{\mu} \pm 1.96\frac{\sigma}{\sqrt{n}}\) for \(x \in \mathbb{R}\) where \(n \geq 30\).
            """.trimIndent(),
        ),
        NotePreset(
            id = "chemistry-ph",
            label = "Chemistry & Units",
            shortLabel = "Chemistry",
            description = "Henderson-Hasselbalch equation, chemical formulas, subscripts, and temperatures.",
            content = """
# Buffer Preparation & pH

- **Henderson-Hasselbalch Equation:** Relates solution \(\mathrm{pH}\) to \(\mathrm{p}K_a\) [12]:
\[\mathrm{pH} = \mathrm{p}K_a + \log\frac{[\text{A}^-]}{[\text{HA}]}\]

- **Dissociation Equilibrium:** \(\ce{CO2 + H2O} \rightleftharpoons \ce{H2CO3} \rightleftharpoons \ce{H+ + HCO3-}\)
- **Storage Conditions:** Hold sterile aqueous buffer at \(2^\circ\text{C}\) to \(8^\circ\text{C}\); discard if precipitate forms (\(\text{conc} > 10^{-3}\text{ M}\)).
            """.trimIndent(),
        ),
    )

    val PREVENTION_PROMPT: String = """
Format your entire response for direct pasting into an editable note without LaTeX:
- Do NOT use LaTeX delimiters like \( \), \[ \], $, or $$
- Do NOT use \text{}, \mathrm{}, \times, \pm, or backslash commands
- Use real Unicode symbols directly (×, ÷, ±, −, ≤, ≥, ≈, ≠, °, →, ⇌, √, ∑, ∫)
- Use real Greek letters directly (α, β, γ, δ, Δ, μ, σ, Σ, λ, θ, ρ, η, Ω, π)
- Use Unicode subscripts and superscripts for units/formulas (H₂O, 10⁻³, m², t₁/₂, Cₘₐₓ)
- Write fractions cleanly inline (e.g., (ln 2) / kₑ or ½)
- Format tables as plain Markdown tables with clean Unicode headers
    """.trimIndent()
}
