import { useState } from "react";

function ForgotPassword({ onBackToLogin }) {
    const [email, setEmail] = useState("");
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);

    const handleSubmit = async (event) => {
        event.preventDefault();

        setMessage("");
        setError("");
        setLoading(true);

        try {
            const response = await fetch(
                "http://localhost:8080/api/auth/forgot-password",
                {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/json",
                    },
                    body: JSON.stringify({
                        email: email,
                    }),
                }
            );

            const data = await response.text();

            if (!response.ok) {
                throw new Error(data || "Failed to send reset link");
            }

            setMessage(
                "If an account exists with this email, a password reset link has been sent."
            );
            setEmail("");
        } catch (error) {
            console.error("Forgot password error:", error);
            setError(
                error.message || "Unable to send password reset link."
            );
        } finally {
            setLoading(false);
        }
    };

    return (
        <div>
            <h1>DevAI Hub</h1>

            <h2>Forgot Password</h2>

            <p>
                Enter your registered email address and we will send you
                a password reset link.
            </p>

            <form onSubmit={handleSubmit}>
                <div>
                    <label>Email</label>
                    <br />

                    <input
                        type="email"
                        placeholder="Enter your registered email"
                        value={email}
                        onChange={(event) =>
                            setEmail(event.target.value)
                        }
                        required
                    />
                </div>

                <br />

                <button type="submit" disabled={loading}>
                    {loading ? "Sending..." : "Send Reset Link"}
                </button>
            </form>

            <br />

            {message && (
                <p>
                    {message}
                </p>
            )}

            {error && (
                <p>
                    {error}
                </p>
            )}

            <br />

            <button type="button" onClick={onBackToLogin}>
                Back to Login
            </button>
        </div>
    );
}

export default ForgotPassword;