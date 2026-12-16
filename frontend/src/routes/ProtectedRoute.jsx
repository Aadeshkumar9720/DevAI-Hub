import { Navigate, useLocation } from "react-router-dom";

function ProtectedRoute({ loggedIn, children }) {
    const location = useLocation();

    if (!loggedIn || !localStorage.getItem("token")) {
        return (
            <Navigate
                to="/login"
                replace
                state={{
                    from: location.pathname + location.search
                }}
            />
        );
    }

    return children;
}

export default ProtectedRoute;