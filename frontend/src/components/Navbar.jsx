import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { athlete, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate('/login');
  }

  return (
    <header className="navbar">
      <NavLink to="/" className="brand" style={{ textDecoration: 'none' }}>
        Stride<span>X</span>
      </NavLink>

      {athlete ? (
        <nav className="nav-links">
          <NavLink to="/upload">Upload GPX</NavLink>
          <NavLink to="/history">Activity History</NavLink>
          <NavLink to="/profile">Performance Profile</NavLink>
          <span className="muted" style={{ fontSize: '0.85rem' }}>
            {athlete.name}
          </span>
          <button type="button" className="btn btn-secondary" onClick={handleLogout}>
            Logout
          </button>
        </nav>
      ) : (
        <nav className="nav-links">
          <NavLink to="/login">Sign In</NavLink>
        </nav>
      )}
    </header>
  );
}
