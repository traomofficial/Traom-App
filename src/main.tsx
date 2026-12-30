import React from 'react';
import ReactDOM from 'react-dom/client';
import App from './App';
import './index.css';
import { TraomProvider } from './store/useTraomStore';

const rootEl = document.getElementById('root');
if (rootEl) {
  ReactDOM.createRoot(rootEl).render(
    <React.StrictMode>
      <TraomProvider>
        <App />
      </TraomProvider>
    </React.StrictMode>,
  );
}
