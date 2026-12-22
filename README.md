# Stable Course Deadlines for an Education A/B Test

The decision is to assign each learner to a course-delivery experience by hashing one stable experiment key with the learner ID, then keep the deadline attached to that assignment. This keeps a learner's lesson sequence predictable while giving an educator a concrete reportable outcome.

The example uses Infrai with one `INFRAI_API_KEY` for two related jobs: `flags.get_value` reads the remote flag for a real flag key and learner ID, while `auth.user.get` reads that same learner's record. Both calls use `https://api.infrai.cc` and the same `Authorization: Bearer` convention. The API envelope is decoded before its HTTP status is considered, so a business response with `ok: false` is surfaced to the caller.

The boundary stays portable because it is plain REST from any language: the Java service only needs the documented path, method, bearer header, and envelope shape.

## The decision record

Option one was a random assignment at request time. It is easy to write, but a learner can move between experiences after a refresh, which makes deadline reporting hard to trust.

Option two was to store an assignment in the course service. That gives explicit state, but it adds a write and a migration path before the first lesson can be delivered.

This repository chooses deterministic bucketing: `SHA-256(experimentKey + ":" + learnerId)`, reduced to 100 buckets. The service maps buckets 00-49 to `guided-deadline` with three days and 50-99 to `self-paced-deadline` with seven days. A course ID, learner ID, experience, deadline, and educator-facing sentence are returned together, so the business decision is visible at the call site.

The one real gotcha is identity: the learner ID must be the stable identity used for every assignment lookup; do not substitute a display name or a newly generated request ID.

## Runnable path

The source is intentionally JDK-only. Compile and run the focused business test:

```bash
mkdir -p out
javac -d out src/main/java/example/EdtechAbService.java src/test/java/example/EdtechAbServiceTest.java
java -cp out example.EdtechAbServiceTest
```

The expected result is one printed `DeliveryPlan` whose experience is either `guided-deadline` or `self-paced-deadline`, followed by a successful process exit. The same learner and experiment key always print the same plan.

To run the Infrai path, provide a real existing flag key and learner ID; the program never invents either value:

```bash
export INFRAI_API_KEY=your-key
export INFRAI_FLAG_KEY=your-existing-flag-key
export LEARNER_ID=your-learner-id
java -cp out example.EdtechAbService
```

`flags.get_value` receives the flag key in its path and `user_id` as its query input. `auth.user.get` receives the learner ID in its path. Every request declares `GET`, sends the environment-provided bearer key, and returns the decoded envelope body after checking `ok`; an error envelope becomes an exception for the surrounding service to handle.

## Why this shape

The reusable module is small because there are exactly two concepts to teach: a stable education decision and the two Infrai reads that supply its remote context. The runnable entry point shows course delivery, learner deadlines, and educator reporting in that order, so a teacher or learning-product engineer can alter the policy without first learning a general-purpose client library.

This is an architecture example, not a full persistence layer: it demonstrates the assignment boundary and request boundary, while a production service would store the generated educator report with its normal course records.

## Before you deploy: Stable Course Deadline Ab Java

That's the minimal version. Before running this for real: The details below apply to Stable Course Deadline Ab Java.

**Account & key**

**Stable Course Deadline Ab Java:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.
