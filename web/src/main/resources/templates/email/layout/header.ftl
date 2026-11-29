<#-- Спільна шапка листів: відкриває документ і зовнішню таблицю-контейнер (поштові клієнти
     погано підтримують CSS-верстку, тому — таблиці й inline-стилі). Логотип — за raw-URL з GitHub. -->
<!DOCTYPE html>
<html lang="uk">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>BookApp</title>
</head>
<body style="margin:0;padding:0;background:#eef1f5;font-family:'Segoe UI',Arial,sans-serif;color:#222;">
<table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="background:#eef1f5;padding:24px 0;">
    <tr>
        <td align="center">
            <table role="presentation" width="600" cellpadding="0" cellspacing="0"
                   style="max-width:600px;background:#ffffff;border:1px solid #dde2e6;border-radius:10px;overflow:hidden;">
                <tr>
                    <td align="center" style="background:#1f2a44;padding:24px 16px 4px;">
                        <img src="${logoUrl}" style="width:150px;margin-bottom:20px;" alt="BookApp">
                    </td>
                </tr>
