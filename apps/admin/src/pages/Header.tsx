// src/components/Header.tsx
import React from 'react';
import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import Logo from '@/components/Logo';

const Header = () => (
  <header className="fixed top-0 left-0 w-full h-[80px] z-50 backdrop-blur-lg shadow-md">
    <div className="w-full max-w-[1200px] mx-auto h-full py-4 px-10 flex justify-between items-center">
      <Logo />
      <div className="flex gap-3">
        <Link to="/login">
          <Button variant="outline" className="border-chair-primary w-[65px] h-[30px] md:w-full md:h-full text-chair-primary hover:bg-chair-primary hover:text-white">
            Sign In
          </Button>
        </Link>
        <Link to="/register">
          <Button className="bg-chair-primary w-[65px] h-[30px] md:w-full md:h-full text-white hover:bg-chair-dark">
            Register
          </Button>
        </Link>
      </div>
    </div>
  </header>
);

export default Header;
