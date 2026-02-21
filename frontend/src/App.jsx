import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { useAuth } from './context/AuthContext';
import Layout from './components/layout/Layout';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import QueryAnalyzer from './pages/QueryAnalyzer';
import Incidents from './pages/Incidents';
import Settings from './pages/Settings';

const PrivateRoute = ({ children }) => {
  const { user } = useAuth();
  return user ? children : <Navigate to="/login" />;
};

const RoleRoute = ({ children, allowedRoles }) => {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" />;
  if (!allowedRoles.includes(user?.role)) return <Navigate to="/dashboard" replace />;
  return children;
};

function App() {
  return (
    <Router>
      <Routes>
        <Route path="/login" element={<Login />} />

        <Route element={<PrivateRoute><Layout /></PrivateRoute>}>
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="/dashboard" element={<Dashboard />} />
          <Route path="/analyzer" element={<QueryAnalyzer />} />
          <Route path="/incidents" element={
            <RoleRoute allowedRoles={['ADMIN', 'DBA']}>
              <Incidents />
            </RoleRoute>
          } />
          <Route path="/settings" element={
            <RoleRoute allowedRoles={['ADMIN']}>
              <Settings />
            </RoleRoute>
          } />
        </Route>
      </Routes>
    </Router>
  );
}

export default App;
