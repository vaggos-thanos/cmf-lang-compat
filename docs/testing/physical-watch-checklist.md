# CMF Watch 3 Pro physical validation

These checks require a paired physical CMF Watch 3 Pro and Nothing X. A successful Android build or phone preview does not verify them.

- [ ] Confirm Nothing X forwards a CMF LangCompat compatibility clone.
- [ ] Confirm the original source notification remains unchanged and visible.
- [ ] Confirm an updated source notification updates one existing clone rather than creating duplicates.
- [ ] Confirm source removal removes only the mapped clone.
- [ ] Confirm `Γιώργος`, `Θανάσης`, and `Ξέχασα` are readable on the watch after transliteration.
- [ ] Send numbered emoji batches and record each exact Unicode grapheme as supported or unsupported.
- [ ] Confirm unknown ZWJ families, flags, keycaps, and skin-tone sequences never appear partially.
- [ ] Confirm silent clones do not vibrate, sound, or create badges when the platform channel settings are unchanged.
- [ ] Confirm CMF LangCompat never appears to connect directly to the watch; Nothing X remains the forwarding path.

Contact-name mirror validation belongs to P1 and must not be reported as implemented or tested by this P0 checklist.
