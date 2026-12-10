# Emotion Detection

## Purpose

Find the user's dominant emotion so the assistant can adjust its tone, for example gentler when
the user is sad or more reassuring when they're anxious.

---

# Emotions

| Emotion   | Prompt hint (sent to the LLM)                                                  |
|-----------|--------------------------------------------------------------------------------|
| SAD       | Be gentle and warm; acknowledge the feeling first.                             |
| LONELY    | Offer warm company; encourage contact with family, friends or community.       |
| ANXIOUS   | Be calm and reassuring; short sentences.                                       |
| ANGRY     | Stay patient, validate the frustration, never argue.                           |
| HAPPY     | Share their joy and show interest.                                             |
| NEUTRAL   | Be friendly and conversational.                                                |

The detected emotion is also returned in the API response (`emotion`).

---

# Phase 1 Implementation: `KeywordEmotionDetector`

* Keyword and phrase rules with word-boundary matching.
* Simple negation handling: "I'm **not** happy" and "I do**n't** feel lonely" are ignored.
* The emotion with the most matches wins. Ties go to the distress emotion
  (ANXIOUS > SAD > LONELY > ANGRY > HAPPY).
* No match means NEUTRAL.

### Why rules rather than the LLM?

* **Zero tokens** and no extra latency, since an extra LLM call would roughly double the cost of each message.
* Deterministic and unit-testable.

### Known limitations

* No sarcasm or deep context ("I'd be happy if someone called" reads as HAPPY).
* English only.

---

# Future Improvements

* Have the main LLM call also return the emotion label (structured output), or use a small local
  classifier model.
* Track emotion over time, for example several sad days in a row could trigger a gentle check-in or caregiver alert.

The detector sits behind the `EmotionDetector` interface, so an implementation can be swapped
by adding a new bean.
