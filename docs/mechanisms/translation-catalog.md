# Translation catalog

Where the text behind every message key comes from, and how an administrator's edits survive a deployment.

The catalog ships in `src/main/resources/i18n/en.json` and `pl.json`, ICU MessageFormat. At startup
`TranslationSynchronizer` brings the `translation` table in line with those files: new keys are added, changed defaults
adopted and keys the code no longer uses dropped.

An admin can override any message. An override survives a new default until it is reset, and it is checked before it
is stored: it must parse as ICU MessageFormat and may use only the placeholders of its default, so a typo cannot break
the message at runtime.

A plural must have every form its language has, `one`, `few`, `many` and `other` in Polish, `one` and `other` in
English, and no other, so a missing `many` or a misspelled `fwe` is refused; `other` alone is enough where the wording
does not depend on the number. The same rules hold for the shipped defaults, and an application with a broken one does
not start.

## Spreadsheet export and import

`GET /api/admin/translations/export` gives the whole catalog as an XLSX sheet, a row per key with the columns `key, pl,
en`, and `POST /api/admin/translations/import` takes an edited copy back, in the field `file` of a multipart form.

The import takes all of the file or nothing. Every row is checked first, and when anything is wrong the answer is `400`
with `errors.translation.import.rejected`, whose `args` list every error at once, so the file is corrected once:

```json
{
  "count": 1,
  "rejections": [
    { "row": 57, "key": "common.save", "language": "pl", "code": "errors.translation.import.emptyMessage", "args": {} }
  ]
}
```

`row` is the number the spreadsheet shows, and `language` is `null` when the error concerns the whole row: a key that
does not exist, or one that is in the file twice. A text is checked by the rules above, and may not be blank or longer
than 2000 characters. One left as the catalog has it is not checked, so an exported file can always be imported, and one
equal to its default removes the override. A key that is not in the file keeps its texts.

The answer to an import that was taken counts the keys, `updated` and `unchanged`.
