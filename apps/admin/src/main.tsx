
import { createRoot } from 'react-dom/client'
import App from './App.tsx'
import './index.css'

// Add a max-width wrapper around the app
const AppWithMaxWidth = () => (
  <div className="mx-auto" style={{ maxWidth: '1440px' }}>
    <App />
  </div>
);

createRoot(document.getElementById("root")!).render(<AppWithMaxWidth />);
