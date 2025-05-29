// src/components/Header.tsx
import React, { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { motion } from "framer-motion";
import { Menu, X, LayoutDashboard } from "lucide-react";
import Logo from "@/components/Logo";
import { Button } from '@/components/ui/button';
import { useAuth } from "@/contexts/AuthContext";

const menuItems = {
  "/": "Home",
  "/products": "Products",
  "/about": "About Us",
  "/contact": "Contact",
};

const Header = () => {
  const location = useLocation();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);
  const { user, isAdmin, logout } = useAuth();

  const toggleMenu = () => setMenuOpen(!menuOpen);

  const handleLogout = () => {
    logout();
    navigate("/");
  };

  return (
    <motion.nav
      initial={{ opacity: 0, y: -20 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.5 }}
      className="fixed top-0 left-0 w-full z-50 backdrop-blur-lg shadow-md bg-white/70"
    >
      <div className="w-full max-w-[1200px] mx-auto flex justify-between items-center px-4 md:px-8 h-20">
        {/* Logo */}
        <Link to="/" className="cursor-pointer">
          <Logo />
        </Link>

        {/* Desktop Nav */}
        <ul className="hidden lg:flex gap-6 items-center">
          {Object.entries(menuItems).map(([href, label]) => (
            <motion.li
              key={href}
              whileHover={{ scale: 1.05 }}
              className="relative group"
            >
              <Link
                to={href}
                className={`text-[14px] transition-all ${
                  location.pathname === href
                    ? "text-chair-secondary"
                    : "text-chair-primary"
                }`}
              >
                {label}
                {/* Underline on hover */}
                {location.pathname !== href && (
                  <span className="absolute left-1/2 bottom-[-4px] w-0 h-[2px] bg-black transition-all duration-300 group-hover:w-full group-hover:left-0"></span>
                )}
              </Link>
            </motion.li>
          ))}
        </ul>

        {/* Desktop Buttons */}
        <div className="hidden lg:flex gap-3">
          {user ? (
            <>
              {isAdmin && location.pathname !== '/admin/dashboard' && (
                <Button 
                  onClick={() => navigate('/admin/dashboard')}
                  variant="outline" 
                  className="border-chair-secondary text-chair-secondary hover:bg-chair-secondary hover:text-white"
                >
                  <LayoutDashboard className="mr-2 h-4 w-4" />
                  Switch to Admin Dashboard
                </Button>
              )}
              <Button 
                onClick={handleLogout}
                variant="outline" 
                className="border-chair-secondary text-chair-secondary hover:bg-chair-secondary hover:text-white"
              >
                Logout
              </Button>
            </>
          ) : (
            <>
              <Link to="/signin">
                <Button variant="outline" className="border-chair-secondary text-chair-secondary hover:bg-chair-secondary hover:text-white">
                  Sign In
                </Button>
              </Link>
              <Link to="/signup">
                <Button className="bg-chair-primary text-white hover:bg-chair-dark">
                  Register
                </Button>
              </Link>
            </>
          )}
        </div>

        {/* Mobile & Tablet Menu Toggle */}
        <div className="flex lg:hidden">
          <button onClick={toggleMenu}>
            {menuOpen ? <X size={24} /> : <Menu size={24} />}
          </button>
        </div>
      </div>

      {/* Mobile/Tablet Dropdown */}
      {menuOpen && (
        <motion.div
          initial={{ opacity: 0, y: -10 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.3 }}
          className="lg:hidden flex flex-col text-center items-center mx-auto max-w-[70%] md:max-w-[30%] w-full max-h-[80vh] overflow-y-auto px-4 pt-6 pb-8 rounded-2xl my-4 gap-4 shadow-md"
        >
          <ul className="flex flex-col items-center gap-4 w-full">
            {Object.entries(menuItems).map(([href, label]) => (
              <li key={href} className="w-full">
                <Link
                  to={href}
                  onClick={() => setMenuOpen(false)}
                  className="block w-full py-2 text-chair-primary text-sm hover:text-chair-secondary"
                >
                  {label}
                </Link>
              </li>
            ))}
          </ul>
          <div className="flex flex-col gap-3 w-40 px-4">
            {user ? (
              <>
                {isAdmin && location.pathname !== '/admin/dashboard' && (
                  <Button 
                    onClick={() => {
                      navigate('/admin/dashboard');
                      setMenuOpen(false);
                    }}
                    variant="outline" 
                    className="border-chair-secondary text-chair-secondary hover:bg-chair-secondary hover:text-white"
                  >
                    <LayoutDashboard className="mr-2 h-4 w-4" />
                    Switch to Admin Dashboard
                  </Button>
                )}
                <Button 
                  onClick={() => {
                    handleLogout();
                    setMenuOpen(false);
                  }}
                  variant="outline" 
                  className="border-chair-secondary text-chair-secondary hover:bg-chair-secondary hover:text-white"
                >
                  Logout
                </Button>
              </>
            ) : (
              <>
                <Link to="/signin" onClick={() => setMenuOpen(false)}>
                  <Button variant="outline" className="border-chair-secondary text-chair-secondary hover:bg-chair-secondary hover:text-white">
                    Sign In
                  </Button>
                </Link>
                <Link to="/signup" onClick={() => setMenuOpen(false)}>
                  <Button className="bg-chair-primary text-white hover:bg-chair-dark">
                    Register
                  </Button>
                </Link>
              </>
            )}
          </div>
        </motion.div>
      )}
    </motion.nav>
  );
};

export default Header;
