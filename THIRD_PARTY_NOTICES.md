# Third-party software and content

AndroidX Media3 1.5.1 — Apache-2.0: https://github.com/androidx/media/blob/release/LICENSE
AndroidX dependencies — Apache-2.0: https://source.android.com/docs/setup/about/licenses
Guava (transitive) — Apache-2.0: https://github.com/google/guava/blob/master/COPYING
System font supplied by Android; no bundled external fonts. Original SHAHEERA vector and custom navigation icons are MIT.

Provider permissions reviewed 2026-12-03:
- Audius: https://docs.audius.co/api/ and https://openaudiofoundation.org/open-music-license.pdf. Skip gated/unlisted/non-streamable tracks and unrecognized alternate licenses.
- Jamendo: https://devportal.jamendo.com/api_terms_of_use and https://developer.jamendo.com/v3.0/tracks. Noncommercial only; track license and credit/backlink required. No offline provider caching.
- Commons: https://commons.wikimedia.org/wiki/Commons:Reusing_content_outside_Wikimedia. Filter license metadata; independently verify questionable recordings.

MIT applies only to original source, not provider content. Before public distribution, audit all resolved dependencies and package full required notices and terms; this list is not an exhaustive SBOM.
