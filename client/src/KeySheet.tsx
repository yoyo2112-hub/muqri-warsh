import React, { useRef, useState } from 'react';
import { checkGeminiKey } from './services/geminiKey';
import { t, tKeyError } from './i18n';
import './KeySheet.css';

/** The reciter's own Gemini key: pasted once, checked with Google, kept on this device (null = removed). */
export const KeySheet: React.FC<{ current: string | null; onSave: (key: string | null) => void; onClose: () => void }> = ({ current, onSave, onClose }) => {
  const [draft, setDraft] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const input = useRef<HTMLInputElement>(null);

  async function save(e: React.FormEvent) {
    e.preventDefault();
    // a key is plain ASCII; a paste can bring invisible marks (U+200F, U+202A...), which fetch refuses in a header
    const key = draft.replace(/[^\x21-\x7e]/g, '').replace(/^["']+|["']+$/g, '');
    if (busy) return;
    if (!key) {
      setError(t('هذا ليس مفتاحاً. المفتاح حروف لاتينية وأرقام، انسخه من Google AI Studio.'));
      return;
    }
    setBusy(true);
    setError('');
    const refused = await checkGeminiKey(key);
    setBusy(false);
    if (refused) setError(tKeyError(refused));
    else onSave(key);
  }

  async function paste() {
    try {
      setDraft((await navigator.clipboard.readText()).trim());
    } catch {
      input.current?.focus(); // no clipboard access: the reciter pastes by hand
    }
  }

  return (
    <div className="sheet" role="dialog" aria-label={t('مفتاح Gemini')}>
      <div className="sheet-head">
        <span>{t('مفتاح Gemini')}</span>
        <button className="link" onClick={onClose}>{t('إغلاق')}</button>
      </div>
      <div className="sheet-body key-sheet">
        <p className="key-intro">
          {t('يسمعك شيخك في المُسَمِّع بنموذج Gemini من Google، بمفتاحك أنت. المفتاح مجاني، ويبقى على هذا الهاتف، ولا يُرسَل إلا إلى Google.')}
        </p>
        <a className="link key-guide" href="/guide" target="_blank" rel="noopener">{t('كيف أحصل على المفتاح؟ (دقيقتان)')}</a>

        {current && (
          <p className="key-saved">
            {t('المفتاح المحفوظ ينتهي بـ')} <bdi dir="ltr">…{current.slice(-4)}</bdi>
          </p>
        )}

        <form className="key-form" onSubmit={save}>
          <label htmlFor="gemini-key">{current ? t('أو الصق مفتاحاً آخر') : t('الصق المفتاح هنا')}</label>
          <div className="key-field">
            <input
              id="gemini-key"
              ref={input}
              dir="ltr"
              autoComplete="off"
              autoCapitalize="none"
              autoCorrect="off"
              spellCheck={false}
              value={draft}
              onChange={(e) => setDraft(e.target.value)}
            />
            <button type="button" className="key-paste" onClick={paste}>{t('لصق')}</button>
          </div>
          <button type="submit" className="key-save" disabled={busy || !draft.trim()}>
            {busy ? t('أتحقّق من المفتاح…') : t('حفظ')}
          </button>
          {error && <p className="key-error" role="alert">{error}</p>}
        </form>

        {current && (
          <button className="link key-remove" onClick={() => onSave(null)}>{t('حذف المفتاح من هذا الهاتف')}</button>
        )}

        <div className="key-caveat">
          <p>{t('في الخطة المجانية قد يطّلع مراجعون من Google على ما يصلها (صوت تلاوتك ونصّها) وتستعمله في تحسين منتجاتها.')}</p>
          <p>{t('ويشترط Google أن يكون صاحب المفتاح قد بلغ 18 سنة.')}</p>
        </div>
      </div>
    </div>
  );
};
