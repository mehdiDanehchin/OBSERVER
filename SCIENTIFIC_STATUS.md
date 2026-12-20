# Scientific Status and Known Critical Limitations

Status date: 2026-12-20

OBSERVER is a research prototype at **evidence level L0**: its tasks implement published
experimental paradigms, but this implementation has not been validated. This page states the
scientific status that applies to the source code in this repository. It is not a substitute for
expert review, a pilot study, or psychometric validation.

> [!WARNING]
> **Not validated.** No expert review, usability pilot, reliability study, validity study, norm
> group or independent replication is documented. Do not use OBSERVER or its results for diagnosis,
> IQ/personality assessment, or clinical, educational or employment decisions.

> [!IMPORTANT]
> Three critical findings remain unresolved: `AUD-C01` (governing-specification conflicts),
> `AUD-C02` (P04 stimulus contrast/background), and `AUD-C03` (P04 readiness gate/feedback declared
> but not executed). No fix has been approved or implemented.

## Evidence level: L0

What is supported:

- The implemented tasks are based on published experimental paradigms, and the repository contains
  protocols, trial generators, scoring code and tests for each registered experiment.

What is **not** supported and is not claimed:

- No independent expert review, usability/comprehension pilot, reliability study, validity study,
  norm group, or independent replication is documented.
- No diagnostic, IQ, personality, clinical, educational or employment decision may be based on
  this application or its output.
- A single session does not establish a stable trait, ability, or diagnosis.
- Results are descriptive session-level indicators; no norms, percentiles or composite scores are
  produced.

## Unresolved critical findings

An independent scientific-integrity review identified three **critical** findings. None has been
resolved, and no fix has been implemented in this release. They are disclosed here so that users
and contributors do not mistake implementation completeness for scientific validity.

### AUD-C01 — Conflicts between governing specifications and implemented protocols

The governing design documents define minimum specifications for several experiments, while the
implemented protocols and code use narrower or different designs without an approved amendment:

- **P02** implements feature-only red-circle search; the governing design requires feature **and
  conjunction** search, different set sizes and trial counts, fixation/timeout timing, and a
  jittered grid.
- **P03** implements a red circle among green circles; the governing design specifies a Gabor patch
  in noise with two difficulty levels, 320 trials, a 150 ms stimulus, a 400 ms mask, practice with
  feedback, and beta.
- **P04** implements set sizes 4/6/8, 120 main trials, 250 ms sample, 1000 ms retention and
  colour-only change; the governing design specifies 4/8/12, 180 trials, 500 ms sample, 900 ms
  blank, and colour-or-identity change.
- **R01** omits the natural-frequency format and format-effect metric required by the governing
  design, and uses numeric options only.
- **R02** uses 6 scenarios × 2 steps and does not implement the specified 5-round design,
  participant-set prior, update ratio, Brier score, log score or consistency metric.
- **R03** does not implement the Wason selection task or the specified 6-item/budget-3 design and
  metrics; it uses a different 4-option/budget-2 evidence-selection task.
- **P05** follows its approved 2×2 design and the approved decision to use no upper RT cutoff, but
  that decision conflicts with the roadmap's 4000 ms display window.

**Status:** expert review required; no decision approved or implemented.

### AUD-C02 — P04 stimulus contrast and theme-dependent background

P04 uses a nine-colour palette that includes black and white, on a background that follows the app
theme. On the default dark theme (`#0B0F14`), black has a contrast ratio of about 1.09:1 and is
effectively invisible. On the light theme (`#F7F9FB`), white, cyan, yellow, green, orange and
magenta are below the 3:1 non-text screening level. Because colour is the only feature that changes
in the task, invisible or low-visibility items change the effective set size and bias accuracy,
d′, and Cowan's K.

**Status:** expert review required; no palette or background change approved or implemented.

### AUD-C03 — P04 readiness gate, practice repeat and feedback are declared but not executed

The P04 protocol (1.1.0) declares a **60%** readiness accuracy gate, a practice repeat on failure,
practice/readiness feedback, and says the threshold and counts are part of the protocol hash. None
of these are implemented: there is no threshold parameter, no accuracy gate, no repeat, and no
feedback, and the threshold is not in the hash.

**Status:** decision ready, but no decision approved or implemented. The current protocol text and
the executed procedure remain inconsistent.

## Other known limitations

- **Timing:** the presentation timestamp is taken from a frame callback, not from a hardware
  photodiode or high-speed-camera measurement; frame-callback time is not proof that stimulus
  pixels have been drawn. No timing validation study exists. Device display, refresh rate, input
  latency and viewing distance affect reaction times.
- **Protocol identity:** protocol hashes do not bind all measurement-relevant stimulus or scenario
  content (for example P04's palette, P01 font/background, R01–R03 scenario wording). Changing such
  content without a protocol version bump may preserve the stored hash.
- **Results and statistics:** some indicators are displayed below documented minimum-sample gates;
  several indicators have no confidence interval. See the protocols and scorer for details.
- **Consent and ethics:** no ethics/IRB approval is documented. Consent is recorded locally with a
  version and timestamp, but a full consent text, user-facing withdrawal/erase-all flow, separate
  optional research-data-donation consent, and an age gate are not implemented.
- **Language and stimuli:** Persian instructions, scenarios and stimuli have not been
  participant-validated; colour-vision deficiency may affect performance.

## What this means for use

- Treat this repository as **source for an in-development research instrument**, not as a
  validated assessment.
- Do not use scores, results, or exports for individual decisions or for claims about a person's
  cognition, personality, mental health or abilities.
- Any study using it needs expert protocol review, a pilot, and ethics/consent review appropriate
  to its setting.
- Scientific decisions about the critical findings above must be recorded and approved before
  changing stimuli, protocols, scoring or analysis.

## License status

No project license has been selected. The repository is provided for inspection and review only;
no rights are granted beyond those GitHub's terms provide. Third-party components remain under
their own licenses (for example, the Vazirmatn font under SIL OFL in
`docs/licenses/vazirmatn-OFL.txt`).
