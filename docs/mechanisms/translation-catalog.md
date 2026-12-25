# Translation catalog

Where the text behind every message key comes from, and how an administrator's edits survive a deployment.

The catalog ships in `src/main/resources/i18n/en.json` and `pl.json`, ICU MessageFormat. At startup
`TranslationSynchronizer` brings the `translation` table in line with those files: new keys are added, changed defaults
adopted and keys the code no longer uses dropped.

An admin can override any message. An override survives a [new default](#outdated-overrides) until it is reset, and it
is checked before it is stored: it must parse as ICU MessageFormat and may use only [the parameters of its
defaults](#parameters), so a typo cannot break the message at runtime.

A plural must have every form its language has, `one`, `few`, `many` and `other` in Polish, `one` and `other` in
English, and no other, so a missing `many` or a misspelled `fwe` is refused; `other` alone is enough where the wording
does not depend on the number. The same rules hold for the shipped defaults, and an application with a broken one does
not start.

## One language is enough

The contract between the code and an administrator:

- the code owns the keys, and ships each with a text in at least one of the supported languages;
- an administrator gives the texts of the other supported languages, and may reword any;
- a key or a language is added only in the code, never through the API or an import.

A key needs a text in one language only, and the application starts without the other. A new error is a new key in one
of the files. The catalog leaves the text out for a reader of the other language, who sees the key itself, such as
`common.save`, until an administrator fills it in through `PUT /api/admin/translations/{key}/{language}` or an import.
It is never taken from the other language: that would look finished, while a key shows what is missing. A key with no
text in any language is a mistake, and the application does not start.

Each language is on its own: a text filled in or changed in Polish does not stop the English one from following its
default at the next deployment. Each is also saved and given back its default on its own, with `PUT` and `DELETE` on
`/api/admin/translations/{key}/{language}`.

## Outdated overrides

An override keeps the default it was written against. When the code ships another one, the override still wins, but it
is outdated: it may say what is no longer true, such as "Delete the account" where the application now deactivates it.
The answer carries the old default and the new one, and the administrator decides:

- to keep the override, by saving the same text again, which is then written against the new default;
- to take the new default, by giving the override up.

An override equal to its default is none, so a new default that says the same as the override ends it. A text filled
in where the language had no default is outdated once the code ships one. `GET /api/admin/translations` answers with
the keys in `items`, each with its `translations`, one for each language: the `text` shown, the `defaultText`, whether
it is `customized`, and the `overriddenDefault` of an outdated one; and `?status=` lists only the texts that are
`MISSING`, `OUTDATED` or `CUSTOMIZED`.

Overrides made before this was recorded count from the default they had at that moment, so they become outdated only
with the next change of it.

## Parameters

The code fills in the same parameters whatever the language, so those a text may use are those of the defaults of its
key, in all languages together. A text without a default of its own is therefore checked too.

| A text                          | Outcome                                                                                 |
|---------------------------------|-----------------------------------------------------------------------------------------|
| uses a parameter no default has | refused: nobody fills it in, and the reader would see `{limit}`                         |
| leaves a parameter out          | accepted: "Too short" is a correct sentence without `{min}`                             |
| is empty                        | refused with `errors.translation.emptyMessage`; an import leaves a missing text missing |

Whether a text without a parameter still says enough is for the person who writes it: no check can tell.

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
does not exist, or one that is in the file twice. A text is checked by the rules above, and may not be longer than 2000
characters. A blank one is an error where the language has a default, and stands for a missing text where it has none,
so an administrator can also fill in the missing texts here. One left as the catalog has it is not checked, so an
exported file can always be imported, and one equal to its default removes the override. A key that is not in the file
keeps its texts.

The answer to an import that was taken counts the keys, `updated` and `unchanged`.

## Who reads it

A client loads one language from `GET /api/translations/{language}`, which is public and answers
`{ "language": "pl", "entries": { "common.save": "Zapisz" } }`, and renders the `code` of every
problem document with it, so an administrator corrects a text without a release of the client. The answer carries an
`ETag` and `Cache-Control: no-cache`, so a browser asks each time whether the texts have changed, and gets an empty
`304` when they have not.

## The language of a request

The catalog's address names the language, and every other answer carries keys, so no answer depends on
`Accept-Language` and none needs `Vary`. The one use of the header is the sign-in: the first of its languages the
application has goes to Keycloak as `ui_locales`. Languages are named by the BCP 47 tags `pl` and `en`; a tag with a
country, such as `pl-PL`, is for a client that writes dates and numbers.
