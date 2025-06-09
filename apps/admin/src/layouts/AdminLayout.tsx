import React from 'react';
import { Outlet } from 'react-router-dom';
import AdminSidebar from '../components/AdminSidebar';

const AdminLayout = () => {
  return (
    <div className="min-h-screen w-full md:flex">
      <AdminSidebar />
      <main className="flex-1 p-8 overflow-auto h-screen overflow-y-auto scrollbar-hide">
        <Outlet />
      </main>
    </div>
  );
};

export default AdminLayout; 