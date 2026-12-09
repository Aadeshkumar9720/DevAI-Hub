import { useState } from "react";
import Login from "./pages/Login";
import Register from "./pages/Register.jsx";
import ForgotPassword from "./pages/ForgotPassword";
import ResetPassword from "./pages/ResetPassword";
import Dashboard from "./pages/Dashboard";

function App() {
    const [loggedIn, setLoggedIn] = useState(
        Boolean(localStorage.getItem("token"))
    );

    const [showRegister, setShowRegister] = useState(false);
    const [showForgotPassword, setShowForgotPassword] = useState(false);

    const isResetPasswordPage =
        window.location.pathname === "/reset-password";

    // Password reset page
    if (!loggedIn && isResetPasswordPage) {
        return <ResetPassword />;
    }

    // Register page
    if (!loggedIn && showRegister) {
        return (
            <Register
                onBackToLogin={() => setShowRegister(false)}
            />
        );
    }

    // Forgot password page
    if (!loggedIn && showForgotPassword) {
        return (
            <ForgotPassword
                onBackToLogin={() => setShowForgotPassword(false)}
            />
        );
    }

    // Login page
    if (!loggedIn) {
        return (
            <Login
                onLogin={() => setLoggedIn(true)}
                onForgotPassword={() => setShowForgotPassword(true)}
                onRegister={() => setShowRegister(true)}
            />
        );
    }

    // Dashboard
    return (
        <Dashboard
            onLogout={() => {
                localStorage.removeItem("token");
                setLoggedIn(false);
            }}
        />
    );
}

export default App;