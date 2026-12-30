# Problems

The kinds of problem the API answers with. The `type` of a problem document (RFC 9457) is the address of its section
here, its `title` is the heading, and its `code` is the key of the text a client shows: [Error
responses](mechanisms/error-responses.md).

A refusal that says no more than its status, such as a path that leads nowhere or a missing permission, has no
section: its type is `about:blank`, and the status says it all.

An address here is part of the API: a heading is never changed once released.

## Translation empty message

**Status 400**, code `errors.translation.emptyMessage`. The text for a language, `language` in the arguments, is
empty. Send a text, or remove the change to return to the default one.

## Translation import invalid file

**Status 400**, code `errors.translation.import.invalidFile`. The file cannot be read as an XLSX workbook. Export the
texts, change them in that file and send it.

## Translation import invalid header

**Status 400**, code `errors.translation.import.invalidHeader`. The first row of the sheet does not name the columns
in `expected` of the arguments. Keep the first row of the export as it is.

## Translation import rejected

**Status 400**, code `errors.translation.import.rejected`. The spreadsheet has errors, listed row by row, and nothing
was imported. Correct the rows and send the file again.

## Translation invalid message

**Status 400**, code `errors.translation.invalidMessage`. The text is not a valid ICU message. Correct its syntax,
such as an unclosed brace.

## Translation language not found

**Status 404**, code `errors.translation.languageNotFound`. The application is not translated into this language. Use
one of the languages the catalog is served in.

## Translation not found

**Status 404**, code `errors.translation.notFound`. There is no such text in the catalog, or there is none any more.
Read the catalog again and use an identifier from there.

## Translation plural forms

**Status 400**, code `errors.translation.pluralForms`. A plural in the text lacks a form its language needs; `forms`
in the arguments names them all. Add the missing forms.

## Translation unknown placeholders

**Status 400**, code `errors.translation.unknownPlaceholders`. The text uses arguments its message is not given;
`placeholders` in the arguments names them. Use only the arguments of the default text.

## User not found

**Status 404**, code `errors.user.notFound`. There is no such user, or there is none any more. Read the list of users
again and use an identifier from there.

## Validation failed

**Status 400**, code `errors.common.validationFailed`. Fields of the request are not valid; `errors` names each with
the keys of its texts. Correct those fields and send the request again.
