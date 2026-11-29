<#-- Лист «Нова книга в каталозі».
     Модель: title, author, year (число), added (рядок yyyy-MM-dd HH:mm), bookUrl, logoUrl, currentYear.
     Вивід ${...} автоматично екранується (HTMLOutputFormat у EmailFreemarkerConfig). -->
<#include "layout/header.ftl">
                <tr>
                    <td style="padding:28px 32px 8px;">
                        <h1 style="margin:0 0 6px;font-size:22px;color:#1f2a44;">Нова книга в каталозі</h1>
                        <p style="margin:0 0 18px;font-size:14px;color:#6b7680;">До каталогу щойно додано нову книгу:</p>

                        <div style="background:#f5f8ff;border:1px solid #c9d6f0;border-left:4px solid #2f6fde;
                                    border-radius:8px;padding:16px 20px;">
                            <p style="margin:0 0 8px;font-size:20px;font-weight:700;color:#1f2a44;">${title}</p>
                            <p style="margin:0;font-size:15px;color:#444;">Автор: <b>${author}</b></p>
                            <p style="margin:4px 0 0;font-size:15px;color:#444;">Рік видання: <b>${year}</b></p>
                        </div>

                        <#if (year < 2000)>
                        <p style="margin:16px 0 0;padding:10px 14px;background:#fff6dd;border:1px solid #f1d58a;
                                  border-radius:6px;color:#a36b00;font-size:14px;">
                            <b>Раритетне видання!</b> Книзі вже ${currentYear - year} р. — справжня бібліографічна цінність.
                        </p>
                        </#if>

                        <p style="margin:18px 0 22px;font-size:13px;color:#6b7680;">Додано: ${added}</p>

                        <a href="${bookUrl}" style="display:inline-block;background:#2f6fde;color:#ffffff;
                           text-decoration:none;font-weight:600;padding:10px 20px;border-radius:6px;">Відкрити в каталозі</a>
                    </td>
                </tr>
                <tr><td style="height:20px;"></td></tr>
<#include "layout/footer.ftl">
