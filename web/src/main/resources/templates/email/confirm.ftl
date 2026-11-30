<#-- Лаб 9: лист підтвердження реєстрації. Модель: username, confirmUrl, logoUrl, currentYear. -->
<#assign footerNote = "Лист надіслано, бо цю адресу вказали під час реєстрації в каталозі.">
<#include "layout/header.ftl">
                <tr>
                    <td style="padding:28px 32px 8px;">
                        <h1 style="margin:0 0 6px;font-size:22px;color:#1f2a44;">Підтвердіть реєстрацію</h1>
                        <p style="margin:0 0 18px;font-size:15px;color:#444;">
                            Вітаємо, <b>${username}</b>! Щоб активувати обліковий запис у каталозі книг,
                            перейдіть за посиланням:
                        </p>
                        <a href="${confirmUrl}" style="display:inline-block;background:#2f6fde;color:#ffffff;
                           text-decoration:none;font-weight:600;padding:10px 20px;border-radius:6px;">Підтвердити e-mail</a>
                        <p style="margin:18px 0 22px;font-size:13px;color:#6b7680;">
                            Посилання одноразове. Якщо ви не реєструвалися, просто проігноруйте цей лист.
                        </p>
                    </td>
                </tr>
                <tr><td style="height:20px;"></td></tr>
<#include "layout/footer.ftl">
