import { useEffect, useState } from 'react';
import { Navigate } from 'react-router-dom';
import axios from 'axios';

function ProtectedRoute({ children, allowedRole }) {
    const [isAuthenticated, setIsAuthenticated] = useState(null);
    const [userRole, setUserRole] = useState(null);

    useEffect(() => {
        async function checkSession() {
            try {
                const response = await axios.get(
                    'http://localhost:8080/api/session',
                    { withCredentials: true }
                );

                setUserRole(response.data.role);
                setIsAuthenticated(true);

            } catch (error) {
                setIsAuthenticated(false);
            }
        }

        checkSession();
    }, []);

    if (isAuthenticated === null) {
        return <p>Checking login session...</p>;
    }

    if (!isAuthenticated) {
        return <Navigate to="/login" replace />;
    }

    if (allowedRole && userRole !== allowedRole) {
        return <Navigate to="/" replace />;
    }

    return children;
}

export default ProtectedRoute;