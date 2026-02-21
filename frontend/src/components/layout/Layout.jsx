import { Outlet, Link, useLocation } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { LayoutDashboard, Target, AlertTriangle, LogOut, Settings } from 'lucide-react';

const Layout = () => {
    const { logout, user } = useAuth();
    const location = useLocation();

    const navItems = [
        { name: 'Dashboard', path: '/dashboard', icon: LayoutDashboard, roles: ['USER', 'DBA', 'ADMIN'] },
        { name: 'Incidents', path: '/incidents', icon: AlertTriangle, roles: ['DBA', 'ADMIN'] },
        { name: 'Query Analyzer', path: '/analyzer', icon: Target, roles: ['USER', 'DBA', 'ADMIN'] },
    ];

    return (
        <div className="flex h-screen overflow-hidden bg-background">
            {/* Sidebar */}
            <aside className="w-64 flex flex-col border-r border-surface bg-surface shadow-lg">
                <div className="p-6">
                    <h1 className="text-2xl font-bold bg-gradient-to-r from-primary to-success bg-clip-text text-transparent">DBIQ Agents</h1>
                    <p className="text-xs text-textMuted mt-1">Smart Performance Monitor</p>
                </div>
                <nav className="flex-1 px-4 space-y-2 mt-4">
                    {navItems.filter(item => item.roles.includes(user?.role || 'USER')).map((item) => {
                        const Icon = item.icon;
                        const isActive = location.pathname.startsWith(item.path);
                        return (
                            <Link
                                key={item.name}
                                to={item.path}
                                className={`flex items-center gap-3 px-4 py-3 rounded-lg transition-all duration-200 ${isActive ? 'bg-primary/10 text-primary font-medium' : 'text-textMuted hover:bg-surface hover:text-textMain'}`}
                            >
                                <Icon size={20} className={isActive ? 'text-primary' : 'opacity-70'} />
                                {item.name}
                            </Link>
                        );
                    })}
                </nav>
                <div className="p-4 border-t border-surface">
                    <div className="flex items-center gap-3 px-4 py-3">
                        <div className="w-8 h-8 rounded-full bg-primary/20 flex items-center justify-center text-primary font-bold">
                            {user?.name?.charAt(0) || 'U'}
                        </div>
                        <div className="flex-1 truncate">
                            <p className="text-sm font-medium text-textMain">{user?.name}</p>
                            <p className="text-xs text-textMuted truncate">{user?.email}</p>
                        </div>
                    </div>
                    <button
                        onClick={logout}
                        className="w-full mt-2 flex items-center gap-3 px-4 py-2 text-sm text-textMuted hover:text-error transition-colors rounded-lg hover:bg-surface"
                    >
                        <LogOut size={16} /> Logout
                    </button>
                </div>
            </aside>

            {/* Main Content */}
            <main className="flex-1 flex flex-col relative overflow-hidden">
                {/* Top Header Placeholder (Toasts will go here) */}
                <header className="h-16 border-b border-surface bg-background/50 backdrop-blur-md flex items-center justify-end px-8 z-10 sticky top-0">
                    <div className="flex items-center gap-4">
                        <span className="flex items-center gap-2 text-sm text-success animate-pulse">
                            <span className="w-2 h-2 rounded-full bg-success inline-block"></span> Live Monitoring Active
                        </span>
                        {user?.role === 'ADMIN' && (
                            <Link to="/settings" className="p-2 text-textMuted hover:text-textMain transition-colors rounded-full hover:bg-surface">
                                <Settings size={20} />
                            </Link>
                        )}
                    </div>
                </header>

                {/* Page Content */}
                <div className="flex-1 overflow-y-auto p-8 content-area">
                    <Outlet />
                </div>
            </main>
        </div>
    );
};

export default Layout;
