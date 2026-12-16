import React from 'react';
import './index.css';
import AppRoot from './AppRoot';
import { createRoot } from 'react-dom/client';

const container = document.getElementById('root');
const root = createRoot(container);
root.render(<AppRoot />);
