# 0008: Refresh repositories as foreground work

- **Status:** proposed
- **Date:** 2026-11-16

## Context

A refresh started from the app (on start when the index is old, by tapping
"Refresh", or by enabling a repository) used to run in a coroutine of the
app process. On a Galaxy Watch 7 (Wear OS 6), Samsung's app freezer froze
OpenWrist about a minute after it left the screen, and for minutes at a
time. The first download of the f-droid.org index, which takes about 70
seconds with the app in front, was still not stored after 15 minutes.

## Decision

`RefreshWorker` runs these refreshes as unique one-time WorkManager work
and promotes itself to a foreground service of type `dataSync`, with a low
importance notification while it runs. A second request while one is
queued or running is ignored. `RepoRefresher` stays unchanged in `repo`.

If Android does not allow starting the foreground service, because the app
went to the background before the worker started, the refresh still runs
without it.

The daily `UpdateCheckWorker` keeps refreshing inside its own job.
Assumption, not verified: the watch does not freeze an app while one of its
jobs runs.

## Alternatives

- Keep the coroutine in the app scope: the watch freezes it, see above.
- An own foreground service without WorkManager: more code for the service
  lifecycle, which WorkManager already handles.
- Expedited work: on Android 12 and later it runs as an expedited job, not
  as a foreground service. Whether the watch freezes such a job is not
  known, so it was not chosen.

## Consequences

- A refresh started in the app finishes even when the user leaves the app.
- The app needs the `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_DATA_SYNC`
  permissions and declares the type on WorkManager's service.
- Users see a notification during a refresh.
- Assumption, not verified: Android may restrict or remove the `dataSync`
  type in later versions; Android 15 already limits it to 6 hours a day.
