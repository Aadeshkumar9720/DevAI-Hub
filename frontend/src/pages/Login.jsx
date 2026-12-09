import { useState } from "react";
import { apiRequest } from "../api/api";

function Login({ onLogin, onForgotPassword, onRegister }) {
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");

    const handleLogin = async (event) => {
        event.preventDefault();

        try {
            const response = await fetch(
                "http://localhost:8080/api/auth/login",
                {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/json",
                    },
                    body: JSON.stringify({
                        email: email,
                        password: password,
                    }),
                }
            );

            const data = await response.json();

            if (!response.ok) {
                throw new Error(
                    data.message || "Login failed"
                );
            }

            localStorage.setItem("token", data.token);
            onLogin();
            const meetings = await apiRequest(
                "/api/projects/1/meetings"
            );

            console.log("Meetings from backend:", meetings);

            console.log("Login successful");

        } catch (error) {
            console.error("Login error:", error);
        }
    };

    return (
        <div>
            <h1>DevAI Hub</h1>

            <h2>Login</h2>

            <form onSubmit={handleLogin}>
                <div>
                    <label>Email</label>
                    <br />
                    <input
                        type="email"
                        placeholder="Enter your email"
                        value={email}
                        onChange={(event) =>
                            setEmail(event.target.value)
                        }
                    />
                </div>

                <br />

                <div>
                    <label>Password</label>
                    <br />
                    <input
                        type="password"
                        placeholder="Enter your password"
                        value={password}
                        onChange={(event) =>
                            setPassword(event.target.value)
                        }
                    />
                </div>

                <br />

                <button type="submit">
                    Login
                </button>
                <br />

                <button
                    type="button"
                    onClick={onForgotPassword}
                >
                    Forgot Password?
                </button>

                <br />

                <button
                    type="button"
                    onClick={onRegister}
                >
                    Register New User
                </button>

            </form>
        </div>
    );
}

export default Login;