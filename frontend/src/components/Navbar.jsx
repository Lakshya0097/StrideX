import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { IconHistory, IconRoute, IconTrend, IconUpload } from './Icons';

export default function Navbar() {
  const { athlete, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate('/login');
  }

  return (
    <header className="navbar">
      <NavLink to="/" className="brand">
        <span className="brand-mark">
          <IconRoute size={16} />
        </span>
        Stride<span>X</span>
      </NavLink>

      {athlete ? (
        <nav className="nav-links" aria-label="Main navigation">
          <NavLink to="/upload">
            <IconUpload size={15} />
            Upload GPX
          </NavLink>
          <NavLink to="/history">
            <IconHistory size={15} />
            History
          </NavLink>
          <NavLink to="/profile">
            <IconTrend size={15} />
            Performance
          </NavLink>
          <span className="nav-user-badge">{athlete.name}</span>
          <button type="button" className="btn btn-secondary" onClick={handleLogout}>
            Logout
          </button>
        </nav>
      ) : (
        <nav className="nav-links" aria-label="Guest navigation">
          <NavLink to="/login">Sign In</NavLink>
        </nav>
      )}
    </header>
  );
}
