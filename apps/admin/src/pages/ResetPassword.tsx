import React, { useState, useEffect } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react'; // 👈 Added
import { Input } from '@/components/ui/input';
import { Button } from '@/components/ui/button';
import { Card, CardHeader, CardContent, CardFooter } from '@/components/ui/card';
import { useToast } from '@/components/ui/use-toast';
import Logo from '@/components/Logo';
import Footer from './Footer';

const ResetPassword = () => {
  const [token, setToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [showNewPassword, setShowNewPassword] = useState(false); // 👈 New state
  const [showConfirmPassword, setShowConfirmPassword] = useState(false); // 👈 New state

  const { toast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  useEffect(() => {
    const searchParams = new URLSearchParams(location.search);
    const rawToken = searchParams.get('token');

    if (rawToken) {
      const extractedToken = decodeURIComponent(rawToken).split('?token=').pop() || rawToken;
      setToken(extractedToken);
    }
  }, [location.search]);

  const isStrongPassword = (password: string) => {
    const strongPasswordRegex = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[\W_]).{8,}$/;
    return strongPasswordRegex.test(password);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();

    if (newPassword !== confirmPassword) {
      toast({
        title: 'Passwords do not match',
        description: 'Please ensure both passwords are the same.',
        variant: 'destructive',
      });
      return;
    }

    if (!isStrongPassword(newPassword)) {
      toast({
        title: 'Weak Password',
        description:
          'Password must be at least 8 characters long and include uppercase, lowercase, number, and special character.',
        variant: 'destructive',
      });
      return;
    }

    setIsSubmitting(true);

    try {
      const response = await fetch(`${import.meta.env.VITE_API_BASE_URL}/auth/reset-password`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ token, newPassword }),
      });

      if (response.ok) {
        toast({
          title: 'Password Reset Successful',
          description: 'You can now log in with your new password.',
        });
        navigate('/signin');
      } else {
        const errorText = await response.text();
        toast({
          title: 'Reset Failed',
          description: errorText || 'An error occurred. Please try again.',
          variant: 'destructive',
        });
      }
    } catch (error) {
      console.error(error);
      toast({
        title: 'Network Error',
        description: 'Please check your connection and try again.',
        variant: 'destructive',
      });
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div>
      <div className="min-h-screen w-full flex flex-col md:grid md:grid-cols-2">
        <div className="bg-chair-light w-full p-12 flex flex-col justify-center items-center gap-4 relative">
          <div className="mb-6 top-8 left-8 md:top-10 md:left-10">
            <Logo />
          </div>
          <div className='max-w-7xl '>
            <div className=" mx-auto">
              <h1 className="text-3xl md:text-4xl font-bold mb-4 text-chair-primary">Reset Your Password</h1>
              <p className="text-lg mb-8 text-chair-dark">
                Enter a new password to regain access to your account.
              </p>
            </div>
          </div>
        </div>

        <div className="bg-white p-12 flex items-center justify-center">
          <div className="w-full max-w-2xl">
            <Card className="border-chair-primary/20">
              <CardHeader>
                <h2 className="text-2xl font-bold text-chair-primary text-center">Set New Password</h2>
              </CardHeader>
              <CardContent>
                <form onSubmit={handleSubmit} className="space-y-4">
                  {/* New Password Field */}
                  <div>
                    <label htmlFor="newPassword" className="block text-sm font-medium text-gray-700">
                      New Password
                    </label>
                    <div className="relative">
                      <Input
                        id="newPassword"
                        type={showNewPassword ? 'text' : 'password'}
                        value={newPassword}
                        onChange={(e) => setNewPassword(e.target.value)}
                        required
                        className="mt-1 pr-10 border-chair-primary/20 focus:border-chair-secondary focus:ring-chair-secondary"
                      />
                      <span
                        onClick={() => setShowNewPassword(!showNewPassword)}
                        className="absolute top-1/2 right-3 transform -translate-y-1/2 text-gray-500 cursor-pointer"
                      >
                        {showNewPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                      </span>
                    </div>
                    <p className="text-xs text-gray-500 mt-1">
                      Must be at least 8 characters and include uppercase, lowercase, number, and special character.
                    </p>
                  </div>

                  {/* Confirm Password Field */}
                  <div>
                    <label htmlFor="confirmPassword" className="block text-sm font-medium text-gray-700">
                      Confirm New Password
                    </label>
                    <div className="relative">
                      <Input
                        id="confirmPassword"
                        type={showConfirmPassword ? 'text' : 'password'}
                        value={confirmPassword}
                        onChange={(e) => setConfirmPassword(e.target.value)}
                        required
                        className="mt-1 pr-10 border-chair-primary/20 focus:border-chair-secondary focus:ring-chair-secondary"
                      />
                      <span
                        onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                        className="absolute top-1/2 right-3 transform -translate-y-1/2 text-gray-500 cursor-pointer"
                      >
                        {showConfirmPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                      </span>
                    </div>
                  </div>

                  <Button
                    type="submit"
                    className="w-full bg-chair-primary hover:bg-chair-dark text-white"
                    disabled={isSubmitting}
                  >
                    {isSubmitting ? 'Resetting...' : 'Reset Password'}
                  </Button>
                </form>
              </CardContent>
              <CardFooter className="justify-center">
                <p className="text-sm text-gray-500">
                  Remembered your password?{' '}
                  <span
                    onClick={() => navigate('/signin')}
                    className="text-chair-secondary font-semibold hover:underline cursor-pointer"
                  >
                    Back to Sign In
                  </span>
                </p>
              </CardFooter>
            </Card>
          </div>
        </div>
      </div>
      <Footer />
    </div>
  );
};

export default ResetPassword;
