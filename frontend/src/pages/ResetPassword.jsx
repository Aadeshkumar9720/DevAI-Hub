import { useState } from "react";

function ResetPassword() {
    const [newPassword, setNewPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);

    const params = new URLSearchParams(window.location.search);
    const token = params.get("token");

    const handleSubmit = async (event) => {
        event.preventDefault();

        setMessage("");
        setError("");

        if (!token) {
            setError("Invalid password reset link.");
            return;
        }

        if (newPassword !== confirmPassword) {
            setError("Passwords do not match.");
            return;
        }

        if (newPassword.length < 8) {
            setError("Password must be at least 8 characters long.");
            return;
        }

        setLoading(true);

        try {
            const response = await fetch(
                "http://localhost:8080/api/auth/reset-password",
                {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/json",
                    },
                    body: JSON.stringify({
                        token: token,
                        newPassword: newPassword,
                        confirmPassword: confirmPassword,
                    }),
                }
            );

            const data = await response.text();

            if (!response.ok) {
                throw new Error(
                    data || "Failed to reset password."
                );
            }

            setMessage(
                "Password reset successfully. You can now login with your new password."
            );

            setNewPassword("");
            setConfirmPassword("");
        } catch (error) {
            console.error("Reset password error:", error);

            setError(
                error.message || "Unable to reset password."
            );
        } finally {
            setLoading(false);
        }
    };

    return (
        <div>
            <h1>DevAI Hub</h1>

            <h2>Reset Password</h2>

            {!token ? (
                <p>
                    Invalid or missing password reset token.
                </p>
            ) : (
                <form onSubmit={handleSubmit}>
                    <div>
                        <label>New Password</label>
                        <br />

                        <input
                            type="password"
                            placeholder="Enter new password"
                            value={newPassword}
                            onChange={(event) =>
                                setNewPassword(event.target.value)
                            }
                            required
                        />
                    </div>

                    <br />

                    <div>
                        <label>Confirm Password</label>
                        <br />

                        <input
                            type="password"
                            placeholder="Confirm new password"
                            value={confirmPassword}
                            onChange={(event) =>
                                setConfirmPassword(event.target.value)
                            }
                            required
                        />
                    </div>

                    <br />

                    <button
                        type="submit"
                        disabled={loading}
                    >
                        {loading
                            ? "Resetting..."
                            : "Reset Password"}
                    </button>
                </form>
            )}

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
        </div>
    );
}

export default ResetPassword;