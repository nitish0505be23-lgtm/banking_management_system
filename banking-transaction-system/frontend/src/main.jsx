import React, { Suspense, lazy } from "react";
import ReactDOM from "react-dom/client";
import { BrowserRouter, Route, Routes } from "react-router-dom";
import App from "./App.jsx";
import "./index.css";

const AdminRoute = lazy(() =>
  import("./AdminDashboard.jsx").then((module) => ({ default: module.AdminRoute })),
);

ReactDOM.createRoot(document.getElementById("root")).render(
  <React.StrictMode>
    <BrowserRouter>
      <Suspense fallback={<div className="admin-gate">Loading admin console…</div>}>
        <Routes>
          <Route element={<AdminRoute />} path="/admin/*" />
          <Route element={<App />} path="*" />
        </Routes>
      </Suspense>
    </BrowserRouter>
  </React.StrictMode>,
);
