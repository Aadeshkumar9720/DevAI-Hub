import { useState } from "react";

import {
    Routes,
    Route,
    Navigate,
    useNavigate,
    useLocation
} from "react-router-dom";

import Login from "./pages/Login";
import Register from "./pages/Register.jsx";
import ForgotPassword from "./pages/ForgotPassword";
import ResetPassword from "./pages/ResetPassword";
import Dashboard from "./pages/Dashboard";

import ProtectedRoute from "./routes/ProtectedRoute";

function App() {

    const navigate = useNavigate();
    const location = useLocation();

    const [loggedIn, setLoggedIn] = useState(
        Boolean(localStorage.getItem("token"))
    );

    const handleLogin = () => {

        setLoggedIn(true);

        const requestedPath = location.state?.from;

        const allowedPath =
            typeof requestedPath === "string" &&
            /^\/(dashboard|projects|profile|search|ai-assistant)(\/|\?|$)/
                .test(requestedPath);

        navigate(
            allowedPath ? requestedPath : "/dashboard",
            { replace: true }
        );
    };

    const handleLogout = () => {

        localStorage.removeItem("token");

        setLoggedIn(false);

        navigate("/login", {
            replace: true,
            state: null
        });
    };

    return (
        <Routes>

            {/* Default Route */}

            <Route
                path="/"
                element={
                    <Navigate
                        to={loggedIn ? "/dashboard" : "/login"}
                        replace
                    />
                }
            />

            {/* Login */}

            <Route
                path="/login"
                element={
                    loggedIn ? (
                        <Navigate to="/dashboard" replace />
                    ) : (
                        <Login
                            onLogin={handleLogin}
                            onForgotPassword={() =>
                                navigate("/forgot-password")
                            }
                            onRegister={() =>
                                navigate("/register")
                            }
                        />
                    )
                }
            />

            {/* Registration */}

            <Route
                path="/register"
                element={
                    loggedIn ? (
                        <Navigate to="/dashboard" replace />
                    ) : (
                        <Register
                            onBackToLogin={() =>
                                navigate("/login")
                            }
                        />
                    )
                }
            />

            {/* Forgot Password */}

            <Route
                path="/forgot-password"
                element={
                    loggedIn ? (
                        <Navigate to="/dashboard" replace />
                    ) : (
                        <ForgotPassword
                            onBackToLogin={() =>
                                navigate("/login")
                            }
                        />
                    )
                }
            />

            {/* Reset Password */}

            <Route
                path="/reset-password"
                element={<ResetPassword />}
            />

            {/* Protected Application Routes */}

            <Route
                path="/*"
                element={
                    <ProtectedRoute loggedIn={loggedIn}>
                        <Dashboard
                            onLogout={handleLogout}
                        />
                    </ProtectedRoute>
                }
            />

        </Routes>
    );
}

export default App;