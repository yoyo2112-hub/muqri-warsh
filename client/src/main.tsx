import React, { useState } from 'react';
import ReactDOM from 'react-dom/client';
import { App } from './App';
import { savedLang, setLang, t, type Lang } from './i18n';
import './index.css';

// Unregister all service workers and wipe stale caches completely
if ('serviceWorker' in navigator) {
  navigator.serviceWorker.getRegistrations().then((registrations) => {
    for (const reg of registrations) {
      reg.unregister();
    }
  });
}
if ('caches' in window) {
  caches.keys().then((keys) => {
    for (const key of keys) {
      caches.delete(key);
    }
  });
}

// Error boundary & fallback display for diagnostics
class RootErrorBoundary extends React.Component<{ children: React.ReactNode }, { hasError: boolean; error: Error | null }> {
  constructor(props: { children: React.ReactNode }) {
    super(props);
    this.state = { hasError: false, error: null };
  }
  static getDerivedStateFromError(error: Error) {
    return { hasError: true, error };
  }
  componentDidCatch(error: Error, errorInfo: React.ErrorInfo) {
    console.error('App Crash:', error, errorInfo);
  }
  render() {
    if (this.state.hasError) {
      return (
        <div style={{ padding: '24px', direction: 'rtl', fontFamily: 'sans-serif', color: '#ffb4b4', backgroundColor: '#1a0505', minHeight: '100vh' }}>
          <h2>{t('حدث خطأ أثناء تحميل الواجهة')}</h2>
          <pre style={{ direction: 'ltr', background: '#2a0a0a', padding: '12px', borderRadius: '8px', overflowX: 'auto' }}>
            {this.state.error?.stack || this.state.error?.message}
          </pre>
          <button onClick={() => { localStorage.clear(); window.location.reload(); }} style={{ padding: '10px 16px', background: '#d32f2f', color: '#fff', border: 'none', borderRadius: '6px', cursor: 'pointer', marginTop: '16px' }}>
            {t('مسح الذاكرة المؤقتة وإعادة التحميل')}
          </button>
        </div>
      );
    }
    return this.props.children;
  }
}

/** The first launch: the interface in French or in Arabic, each written in its own script. */
const LangGate: React.FC<{ onPick: (l: Lang) => void }> = ({ onPick }) => (
  <div className="lang-gate">
    <h1 className="lang-gate-brand">المُسَمِّع</h1>
    <p className="lang-gate-sub">اختر اللغة · Choisissez la langue</p>
    <button
      className="lang-gate-btn"
      lang="fr"
      onClick={() => {
        setLang('fr');
        onPick('fr');
      }}
    >
      Français
    </button>
    <button
      className="lang-gate-btn"
      lang="ar"
      onClick={() => {
        setLang('ar');
        onPick('ar');
      }}
    >
      العربية
    </button>
    <p className="lang-gate-note" lang="fr">
      Le maître parle arabe ; l’interface peut être en français. Vous pourrez changer de langue à tout moment, par le
      bouton en haut de l’écran.
    </p>
  </div>
);

/** The language, asked once, then remembered on the device. */
const Root: React.FC = () => {
  const [chosen, setChosen] = useState<Lang | null>(savedLang);
  if (!chosen) return <LangGate onPick={setChosen} />;
  return <App />;
};

ReactDOM.createRoot(document.getElementById('root')!).render(
  <RootErrorBoundary>
    <Root />
  </RootErrorBoundary>
);
