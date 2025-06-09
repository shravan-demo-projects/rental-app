import React from "react";
import { LogOut, User, LayoutDashboard, Menu } from "lucide-react";
import { Button } from "@/components/ui/button";
import LogoDark from "@/components/LogoDark";
import { useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from "@/contexts/AuthContext";
import { useState } from "react";
import Logo from "./Logo";

const AdminSidebar = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { isAdmin, logout } = useAuth();

  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [activeModule, setActiveModule] = useState("dashboard");
  const toggleSidebar = () => setSidebarOpen(!sidebarOpen);

  const handleLogout = () => {
    logout();
    navigate('/signin');
  };

  const isActive = (path: string) => {
    return location.pathname === `/admin/${path}`;
  };

  const handleNavigation = (path: string) => {
    navigate(`/admin/${path}`);
    if (sidebarOpen) setSidebarOpen(false);
  };

  return (
    <div>

      {/* Sidebar for mobile/tablet */}
      <div className={`fixed top-0 left-0 h-full z-40 bg-chair-primary text-white px-6 py-8 transition-transform transform flex flex-col justify-between ${sidebarOpen ? "translate-x-0" : "-translate-x-full"} md:hidden`}>
        <div>
          <div className="mb-8 flex items-center justify-center">
            <LogoDark />
          </div>
          <nav className="space-y-4 flex flex-col">
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('dashboard') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('dashboard')}
            >
              <LayoutDashboard className="mr-2 h-4 w-4" />
              Dashboard
            </Button>
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('about') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('about')}
            >
              About Us
            </Button>
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('products') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('products')}
            >
              Manage Products
            </Button>
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('drivers') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('drivers')}
            >
              Manage Drivers
            </Button>
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('pincode') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('pincode')}
            >
              Pincode
            </Button>
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('contact') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('contact')}
            >
              Contact
            </Button>
            
            {/* Switch to User View Button */}
            <Button 
              variant="ghost" 
              className="justify-start text-white hover:bg-white hover:text-chair-primary mt-4 border-t border-white/20 pt-4"
              onClick={() => navigate('/user-portal')}
            >
              <User className="mr-2 h-4 w-4" />
              Switch to User View
            </Button>
          </nav>
        </div>
        <Button variant="ghost" className="w-full justify-start text-white hover:bg-white hover:text-chair-primary" onClick={handleLogout}>
          <LogOut className="mr-2 h-5 w-5" /> Logout
        </Button>
      </div>

      <aside className="hidden md:flex md:flex-col bg-chair-primary text-white px-6 py-8 justify-between h-screen">
        <div>
          <div className="mb-8 flex items-center justify-center">
            <LogoDark />
          </div>
          <nav className="space-y-4 flex flex-col">
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('dashboard') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('dashboard')}
            >
              <LayoutDashboard className="mr-2 h-4 w-4" />
              Dashboard
            </Button>
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('about') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('about')}
            >
              About Us
            </Button>
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('products') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('products')}
            >
              Manage Products
            </Button>
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('drivers') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('drivers')}
            >
              Manage Drivers
            </Button>
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('pincode') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('pincode')}
            >
              Pincode
            </Button>
            <Button 
              variant="ghost" 
              className={`justify-start text-white hover:bg-white hover:text-chair-primary ${isActive('contact') ? 'bg-white text-chair-primary' : ''}`} 
              onClick={() => handleNavigation('contact')}
            >
              Contact
            </Button>
            
            {/* Switch to User View Button */}
            <Button 
              variant="ghost" 
              className="justify-start text-white hover:bg-white hover:text-chair-primary mt-4 border-t border-white/20 pt-4"
              onClick={() => navigate('/user-portal')}
            >
              <User className="mr-2 h-4 w-4" />
              Switch to User View
            </Button>
          </nav>
        </div>

        <Button 
          variant="ghost" 
          className="justify-start text-white hover:bg-white hover:text-chair-primary"
          onClick={handleLogout}
        >
          <LogOut className="mr-2 h-4 w-4" />
          Logout
        </Button>
      </aside>

      {/* Main content */}
      <div className="flex-1 flex flex-col">
        {/* Top bar */}
        <header className="flex items-center justify-between bg-white border-b p-4 shadow-sm md:hidden">
          <div className="flex items-center gap-2">
            <Button variant="ghost" size="icon" onClick={toggleSidebar}>
              <Menu className="h-6 w-6 text-chair-primary" />
            </Button>
            <Logo />
          </div>
        </header>
      </div>
    </div>
  );
};

export default AdminSidebar; 