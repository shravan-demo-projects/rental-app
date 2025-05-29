import React from 'react';
import { Outlet } from 'react-router-dom';
import Header from '@/pages/Header';
import Footer from '@/pages/Footer';

const UserLayout = () => {
  return (
    <div className="min-h-screen w-full flex flex-col">
      <Header />
      <main className="flex-1 mt-[80px]">
        <Outlet />
      </main>
      <Footer />
    </div>
  );
};

export default UserLayout; 