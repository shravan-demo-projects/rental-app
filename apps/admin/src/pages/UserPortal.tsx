import React from 'react';
import { useNavigate } from 'react-router-dom';
import { Card, CardHeader, CardContent } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import Logo from '@/components/Logo';
import Footer from './Footer';

const UserPortal = () => {
  const navigate = useNavigate();

  const handleLogout = () => {
    // Remove the token from localStorage
    localStorage.removeItem('token');
    
    // Navigate to the login page
    navigate('/signin');
  };

  return (
    <div className="min-h-screen w-full flex flex-col">
      {/* Header */}
      <header className="bg-chair-light w-full p-4 flex justify-between items-center shadow-md">
        <Logo />
        <Button 
          className="bg-chair-secondary text-white hover:bg-chair-dark"
          onClick={handleLogout}
        >
          Logout
        </Button>
      </header>

      {/* Main Content */}
      <main className="w-full flex-1 justify-center items-center bg-gray-50 py-12 px-6 md:px-20">
        <div className=' flex-1 items-center justify-center'>
          <h1 className="text-3xl font-bold text-chair-primary mb-8 text-center">
            Welcome, John Doe
          </h1>

          <div className="grid gap-8 md:grid-cols-2">
            {/* Rentals Section */}
            <Card className="border-chair-primary/20">
              <CardHeader>
                <h2 className="text-xl font-semibold text-chair-primary">My Rentals</h2>
              </CardHeader>
              <CardContent>
                <ul className="space-y-4">
                  <li className="flex justify-between border-b pb-2">
                    <span>Electric Wheelchair</span>
                    <span className="text-sm text-gray-600">Rented until: 12 June 2025</span>
                  </li>
                  <li className="flex justify-between border-b pb-2">
                    <span>Manual Wheelchair</span>
                    <span className="text-sm text-gray-600">Returned: 2 May 2025</span>
                  </li>
                </ul>
              </CardContent>
            </Card>

            {/* Account Info Section */}
            <Card className="border-chair-primary/20">
              <CardHeader>
                <h2 className="text-xl font-semibold text-chair-primary">Account Details</h2>
              </CardHeader>
              <CardContent className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700">Name</label>
                  <Input value="John Doe" readOnly />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700">Email</label>
                  <Input value="john@example.com" readOnly />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700">Phone</label>
                  <Input value="+1 234 567 8901" readOnly />
                </div>
              </CardContent>
            </Card>

            {/* Support Section */}
            <Card className="border-chair-primary/20 md:col-span-2">
              <CardHeader>
                <h2 className="text-xl font-semibold text-chair-primary">Need Help?</h2>
              </CardHeader>
              <CardContent>
                <p className="text-gray-700 mb-4">
                  If you have any issues with your rentals or account, feel free to reach out to our support team.
                </p>
                <Button className="bg-chair-primary text-white hover:bg-chair-dark">Contact Support</Button>
              </CardContent>
            </Card>
          </div>
        </div>
      </main>

      {/* Footer */}
      <Footer />
    </div>
  );
};

export default UserPortal;
