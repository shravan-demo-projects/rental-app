
import React from 'react';
import { Link } from 'react-router-dom';

const Logo: React.FC = () => {
  return (
    <Link to="/" className="flex items-center">
      <div className="text-chair-primary font-bold text-xl md:text-3xl font-serif relative">
        <span className="text-chair-secondary">R</span>ite
        <span className="text-chair-secondary">W</span>ay
        <span className="ml-1">Medical</span>
        <div className="absolute -bottom-1 left-0 w-full h-0.5 bg-chair-secondary"></div>
      </div>
    </Link>
  );
};

export default Logo;
