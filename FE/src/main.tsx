import "./polyfills";
import React from "react";
import ReactDOM from "react-dom/client";
import "@fontsource/be-vietnam-pro/400.css";
import "@fontsource/be-vietnam-pro/500.css";
import "@fontsource/be-vietnam-pro/600.css";
import "@fontsource/be-vietnam-pro/700.css";
import App from "./App";
import "./styles/tokens.css";
import "./styles/app.css";
import "./styles/mobile.css";
import { startResponsiveTables } from "./shared/responsiveTables";
import { startSelectDropdown } from "./shared/selectDropdown";

startResponsiveTables();
startSelectDropdown();

ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
);
