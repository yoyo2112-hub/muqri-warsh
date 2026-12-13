// The interface in French or in Arabic (this fork adds French; upstream is Arabic only).
//
// Every string on screen is written in the code in its Arabic form, which is the key: `t('أستمع إليك')` returns the
// French when the interface is French, and the Arabic itself when it is Arabic, so a missing entry never breaks a
// screen, it only leaves that one line in Arabic. The Qur'an, the riwayat names and the teacher's own words are not
// interface text and stay in Arabic in both languages.
//
// The direction of the page follows the language (rtl / ltr); the mushaf and the recitation lines stay rtl on their
// own (see index.css).

export type Lang = 'fr' | 'ar';

const STORE = 'musammi_ui_lang';

/** What the reciter chose last time, or null the first time (then the app asks). */
export function savedLang(): Lang | null {
  try {
    const v = localStorage.getItem(STORE);
    return v === 'fr' || v === 'ar' ? v : null;
  } catch {
    return null;
  }
}

/** ?lang=fr or ?lang=ar picks the interface for this visit and remembers it (a link, or the first launch). */
function fromUrl(): Lang | null {
  try {
    const v = new URLSearchParams(location.search).get('lang');
    return v === 'fr' || v === 'ar' ? v : null;
  } catch {
    return null;
  }
}

let current: Lang = fromUrl() ?? savedLang() ?? 'fr';
if (fromUrl()) {
  try {
    localStorage.setItem(STORE, current);
  } catch {
    /* private mode */
  }
}

export const lang = (): Lang => current;

export function setLang(l: Lang) {
  current = l;
  try {
    localStorage.setItem(STORE, l);
  } catch {
    /* private mode: the choice lasts this visit only */
  }
  applyDir();
}

/** The page's direction and language, for the fonts and the layout. */
export function applyDir() {
  const el = document.documentElement;
  el.lang = current;
  el.dir = current === 'ar' ? 'rtl' : 'ltr';
  el.dataset.lang = current;
}

applyDir();

const FR: Record<string, string> = {
  // ── the teacher's state line ───────────────────────────────────────────────
  'اضغط وتكلّم': 'Touchez et récitez',
  'جارٍ الاتصال…': 'Connexion…',
  'لحظة، أستأنف الجلسة…': 'Un instant, je reprends la séance…',
  'الشبكة بطيئة، صوتك لم يصل بعد': 'Réseau lent, votre voix n’arrive pas encore',
  'الشيخ يتكلّم': 'Le cheikh parle',
  'معك في صلاتك': 'Je suis avec vous dans votre prière',
  'لا تصلني كلماتك: قرّب الهاتف أو ارفع صوتك': 'Je n’entends pas vos mots : approchez le téléphone ou parlez plus fort',
  'كلمة لم أتابعها في المصحف': 'Un mot que je n’ai pas suivi dans le mushaf',
  'صوتك يصلني': 'Votre voix me parvient',
  'أستمع إليك': 'Je vous écoute',
  'في الصلاة': 'En prière',
  'يُتلى': 'Récitation en cours',

  // ── the screen at rest ────────────────────────────────────────────────────
  'المُسَمِّع': 'Muqriʾ Warsh',
  'ليسمعك شيخك يحتاج المُسَمِّع مفتاح Gemini، وهو مجاني من Google.':
    'Pour vous écouter, l’app a besoin d’une clé Gemini, gratuite chez Google.',
  'أدخل مفتاحك': 'Saisir ma clé',
  'قل ما ستقرأ ثم اقرأ، واسأل شيخك عن الخطأ أو المعنى أو القراءات، أو قل «اختبرني».':
    'Dites ce que vous allez réciter, puis récitez. Interrogez le maître sur l’erreur, le sens ou les lectures, ou dites «اختبرني» (interroge-moi).',
  'وللصلاة: اضغط ثم كبّر واقرأ؛ يعرف شيخك أنك تصلّي ويفتح عليك إذا نسيت. اترك الشاشة مفتوحة، فهي تُظلم وحدها.':
    'Pour la prière : touchez, puis faites le takbîr et récitez ; le maître sait que vous priez et vous souffle le mot oublié. Laissez l’écran allumé : il s’assombrit de lui-même.',
  'وصفحة المصحف بدل هذه الشاشة: قل «افتح المصحف» أو اضغط زرّ المصحف أعلاه.':
    'La page du mushaf à la place de cet écran : dites «افتح المصحف» ou touchez le livre en haut.',
  'مفتاح Gemini': 'Clé Gemini',
  'أدخل مفتاح Gemini': 'Saisir la clé Gemini',
  'الكتابة مخفية في هذه الجلسة': 'Texte masqué pour cette séance',
  'إخفاء الكتابة': 'Masquer le texte',
  'إظهار الكتابة': 'Afficher le texte',
  'إنهاء': 'Terminer',
  'إخفاء': 'Masquer',
  'إيقاف التلاوة': 'Arrêter la récitation',
  'إنهاء الجلسة': 'Terminer la séance',
  'ابدأ': 'Commencer',
  'إظهار الشاشة': 'Afficher l’écran',
  'تعذّر تحميل بيانات المصحف': 'Impossible de charger les données du mushaf',

  // ── the sheets ────────────────────────────────────────────────────────────
  'الرواية': 'La riwaya',
  'إغلاق': 'Fermer',
  'الجلسات السابقة': 'Séances précédentes',
  'ويمكنك أن تطلبها من شيخك بصوتك في أثناء الجلسة: «سأقرأ برواية قالون»، فينتقل إليها دون أن يسألك.':
    'Vous pouvez aussi la demander de vive voix pendant la séance : «سأقرأ برواية قالون» ; le maître y passe sans vous interroger.',
  'ورش عن نافع': 'Warsh d’après Nāfiʿ',

  // ── the mushaf screen ─────────────────────────────────────────────────────
  'المُسَمِّع · وضع المصحف': 'Muqriʾ Warsh · page du mushaf',
  'يُفتح المصحف…': 'Ouverture du mushaf…',
  'مخفية': 'masqué',
  'ظاهرة': 'visible',
  'أظهر الكتابة': 'Afficher le texte',
  'أخفِ الكتابة': 'Masquer le texte',
  'الفهرس': 'Index',
  'المزيد': 'Plus',
  'الصفحة': 'Page',
  'رقم الصفحة': 'Numéro de page',
  'ليسمعك شيخك يحتاج التطبيق مفتاح Gemini، وهو مجاني من Google.':
    'Pour vous écouter, l’app a besoin d’une clé Gemini, gratuite chez Google.',
  'اضغط الدائرة واقرأ من الصفحة التي أمامك: يسكت شيخك ما دمتَ مصيباً، ويقول «أعِد» عند الخطأ. لا فتح هنا: أظهِر الصفحة بالعين، أو اضغط عليها مطوّلاً.':
    'Touchez le cercle et récitez depuis la page ouverte : le maître se tait tant que vous êtes juste, et dit «أعِد» à l’erreur. Pas de souffle ici : affichez la page avec l’œil, ou appuyez longuement dessus.',
  'قلّب إلى صفحة لتقرأ منها، أو اقرأ من موضع آخر فتنتقل إليه. «أسمعني الآية» يتلوها الكوشي وتُعلَّم كلماته. وللصلاة: كبّر واقرأ.':
    'Tournez à une page pour réciter depuis elle, ou récitez d’ailleurs et la page vous suit. «أسمعني الآية» fait réciter al-Kushī, mot à mot. Pour la prière : faites le takbîr et récitez.',
  'وبصوتك: «أخفِ الكتابة»، و«شغّل ما قلت» إن اعترضتَ على «أعِد»، و«راجع الجلسة»، و«ارجع إلى الكلام» لشاشة المُسَمِّع.':
    'De vive voix : «أخفِ الكتابة» ; «شغّل ما قلت» si vous contestez un «أعِد» ; «راجع الجلسة» pour revoir la séance ; «ارجع إلى الكلام» pour revenir à l’écran de conversation.',
  'شاشة الكلام (المُسَمِّع بروايته الثماني)': 'Écran de conversation (les huit riwayat)',
  'دليل البدء': 'Guide de démarrage (en arabe)',

  // ── the key sheet ─────────────────────────────────────────────────────────
  'يسمعك شيخك في المُسَمِّع بنموذج Gemini من Google، بمفتاحك أنت. المفتاح مجاني، ويبقى على هذا الهاتف، ولا يُرسَل إلا إلى Google.':
    'Le maître vous écoute grâce au modèle Gemini de Google, avec votre propre clé. La clé est gratuite, reste sur ce téléphone et n’est envoyée qu’à Google.',
  'كيف أحصل على المفتاح؟ (دقيقتان)': 'Comment obtenir la clé ? (deux minutes)',
  'المفتاح المحفوظ ينتهي بـ': 'La clé enregistrée se termine par',
  'أو الصق مفتاحاً آخر': 'Ou collez une autre clé',
  'الصق المفتاح هنا': 'Collez la clé ici',
  'لصق': 'Coller',
  'حفظ': 'Enregistrer',
  'أتحقّق من المفتاح…': 'Je vérifie la clé…',
  'حذف المفتاح من هذا الهاتف': 'Supprimer la clé de ce téléphone',
  'هذا ليس مفتاحاً. المفتاح حروف لاتينية وأرقام، انسخه من Google AI Studio.':
    'Ce n’est pas une clé. Une clé, ce sont des lettres et des chiffres latins, copiés depuis Google AI Studio.',
  'في الخطة المجانية قد يطّلع مراجعون من Google على ما يصلها (صوت تلاوتك ونصّها) وتستعمله في تحسين منتجاتها.':
    'Avec l’offre gratuite, des relecteurs de Google peuvent consulter ce qui lui parvient (l’audio de votre récitation et sa transcription) et l’utiliser pour améliorer ses produits.',
  'ويشترط Google أن يكون صاحب المفتاح قد بلغ 18 سنة.': 'Google exige que le titulaire de la clé ait 18 ans révolus.',
  'رفضت Google هذا المفتاح. تأكّد أنك نسخته كاملاً، أو أنشئ مفتاحاً جديداً.':
    'Google a refusé cette clé. Vérifiez que vous l’avez copiée en entier, ou créez-en une nouvelle.',
  'انتهت الحصة المجانية من Gemini لهذا اليوم. تتجدّد غداً إن شاء الله.':
    'Le quota gratuit de Gemini pour aujourd’hui est épuisé. Il se renouvelle demain.',
  'تعذّر الوصول إلى Google. تحقّق من اتصالك بالإنترنت.':
    'Impossible de joindre Google. Vérifiez votre connexion Internet.',

  // ── the error boundary ────────────────────────────────────────────────────
  'حدث خطأ أثناء تحميل الواجهة': 'Une erreur est survenue au chargement de l’interface',
  'مسح الذاكرة المؤقتة وإعادة التحميل': 'Vider la mémoire et recharger',

  // ── this fork's own strings ───────────────────────────────────────────────
  'اختر اللغة': 'Choisissez la langue',
  'العربية': 'العربية',
  'Français': 'Français',
  'المُسَمِّع الذي يسمعك': 'Muqriʾ Warsh',
  'تغيير اللغة': 'Changer de langue',
  'وضع المصحف: صفحة المصحف بدل الكلام': 'Page du mushaf au lieu de la conversation',
  'الرواية، اضغط للتغيير': 'La riwaya, appuyez pour changer',
  'هذا التطبيق نسخة مستقلّة من المُسَمِّع (AGPL-3.0)، يقرأ برواية ورش افتراضياً.':
    'Cette app est une version indépendante d’al-Musammiʿ (AGPL-3.0) ; Warsh par défaut.',
};


/** Google's own refusal (services/geminiKey.ts), in the interface's language. */
export function tKeyError(message: string): string {
  const known = t(message);
  if (known !== message) return known;
  const prefix = 'تعذّر إصدار تصريح الاتصال من Google: ';
  if (message.startsWith(prefix)) {
    return current === 'fr'
      ? "Google n'a pas pu délivrer l'autorisation de connexion : " + message.slice(prefix.length)
      : message;
  }
  return message;
}

/** The interface string: French when the interface is French, the Arabic itself otherwise. */
export function t(ar: string): string {
  return current === 'fr' ? (FR[ar] ?? ar) : ar;
}
