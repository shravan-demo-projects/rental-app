import React, { useState } from 'react';
import axios from 'axios';
import { Link, useNavigate } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Card, CardContent, CardFooter, CardHeader } from '@/components/ui/card';
import { Eye, EyeOff, Loader2 } from 'lucide-react';
import Logo from '@/components/Logo';
import { useToast } from '@/components/ui/use-toast';
import { useAuth } from "@/contexts/AuthContext";

// Interface for decoded JWT token
interface DecodedToken {
  roles: string[];
  sub: string;
  iat: number;
  exp: number;
}

const Login = () => {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const { toast } = useToast();
  const navigate = useNavigate();
  const { login } = useAuth();
  
  // Function to decode JWT token
  const decodeToken = (token: string): DecodedToken => {
    try {
      // Get the payload part of the JWT (second part)
      const base64Url = token.split('.')[1];
      const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
      const jsonPayload = decodeURIComponent(
        atob(base64)
          .split('')
          .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
          .join('')
      );
      return JSON.parse(jsonPayload);
    } catch (error) {
      console.error('Error decoding token:', error);
      return { roles: [], sub: '', iat: 0, exp: 0 };
    }
  };

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsLoading(true);
    console.log("BAseurl---->",import.meta.env.VITE_API_BASE_URL);

    try {
      // POST request to backend login API
      console.log("BAseurl---->",`${import.meta.env.VITE_API_BASE_URL}/auth/signin`);
      const response = await axios.post(`${import.meta.env.VITE_API_BASE_URL}/auth/signin`, {
        email: email,
        password: password
      });

      // If login is successful, get JWT token
      const token = response.data;
      console.log('Login successful:', token);

      // Save token to localStorage
      localStorage.setItem('token', token);

      // Decode token to get user roles
      const decodedToken = decodeToken(token);
      console.log('Decoded token:', decodedToken);

      toast({
        title: 'Login Successful',
        description: 'Welcome back!',
      });

      // Check if user has ADMIN role
      const hasAdminRole = decodedToken.roles.includes('ADMIN');

      // Login with user data including role
      login({
        id: decodedToken.sub,
        email: email,
        role: hasAdminRole ? 'admin' : 'user'
      });

      // Navigate based on user role
      if (hasAdminRole) {
        navigate('/admin/dashboard');
      } else {
        navigate('/user-portal');
      }

    } catch (error: any) {
      console.error('Login failed:', error.response?.data || error.message);

      toast({
        title: 'Login Failed',
        description: error.response?.data?.message || 'Invalid credentials',
        variant: 'destructive',
      });
    } finally {
      setIsLoading(false);
    }
  };

  return (
    // ⬇ Use flex-col for mobile, grid-cols-2 for md+
    <div>
      <div className="min-h-screen w-full flex flex-col md:grid md:grid-cols-2">
        {/* Left Section - Welcome Content (NOW visible on mobile too) */}
        <div className="bg-chair-light w-full  p-12 flex flex-col justify-center items-center gap-4 relative">
          <div className="mb-6 top-8 left-8 md:top-10 md:left-10">
            <Logo />
          </div>
          <div className='max-w-7xl '>
            <div className="mx-auto">
              <h1 className="text-3xl md:text-4xl font-bold mb-4 text-chair-primary">
                Welcome Back
              </h1>
              <p className="text-base md:text-lg mb-8 text-chair-dark">
                Sign in to access your account, manage your rentals, and continue your journey with RiteWay Medical's mobility solutions.
              </p>
              <div className="relative h-48 md:h-96 overflow-hidden rounded-lg shadow-xl">
                <img 
                  src="https://plus.unsplash.com/premium_photo-1663134006880-30c4dfd0a439?fm=jpg&q=60&w=3000&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8MXx8d2hlZWxjaGFpcnxlbnwwfHwwfHx8MA%3D%3D" 
                  alt="Person in wheelchair at desk" 
                  className="w-full h-full object-cover"
                />
              </div>
            </div>
          </div>
        </div>

        {/* Right Section - Login Form */}
        <div className="bg-white p-12 flex items-center justify-center">
          <div className="w-full max-w-2xl">
            <Card className="border-chair-primary/20">
              <CardHeader>
                <h2 className="text-2xl font-bold text-chair-primary text-center">Sign In</h2>
                <p className="text-gray-500 text-center">Access your RiteWay Medical account</p>
              </CardHeader>
              <CardContent>
                <form onSubmit={handleLogin} className="space-y-4">
                  <div className="space-y-2">
                    <label htmlFor="email" className="text-sm font-medium text-gray-700">
                      Email
                    </label>
                    <Input
                      id="email"
                      type="email"
                      placeholder="Enter your email"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      required
                      disabled={isLoading}
                      className="border-chair-primary/20 focus:border-chair-secondary focus:ring-chair-secondary"
                    />
                  </div>
                  
                  <div className="space-y-2">
                    <div className="flex justify-between">
                      <label htmlFor="password" className="text-sm font-medium text-gray-700">
                        Password
                      </label>
                      <Link to="/forgot-password" className="text-sm text-chair-secondary hover:underline">
                        Forgot Password?
                      </Link>
                    </div>
                    <div className="relative">
                      <Input
                        id="password"
                        type={showPassword ? "text" : "password"}
                        placeholder="Enter your password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        required
                        disabled={isLoading}
                        className="border-chair-primary/20 focus:border-chair-secondary focus:ring-chair-secondary pr-10"
                      />
                      <button
                        type="button"
                        onClick={() => setShowPassword(!showPassword)}
                        className="absolute right-3 top-1/2 transform -translate-y-1/2 text-gray-500"
                        disabled={isLoading}
                      >
                        {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                      </button>
                    </div>
                  </div>
                  
                  <Button 
                    type="submit" 
                    className="w-full bg-chair-primary hover:bg-chair-dark text-white"
                    disabled={isLoading}
                  >
                    {isLoading ? (
                      <>
                        <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                        Signing In...
                      </>
                    ) : (
                      "Sign In"
                    )}
                  </Button>
                </form>
              </CardContent>
              <CardFooter className="justify-center">
                <p className="text-sm text-gray-500">
                  Don't have an account?{" "}
                  <Link to="/signup" className="text-chair-secondary font-semibold hover:underline">
                    Register Now
                  </Link>
                </p>
              </CardFooter>
            </Card>
          </div>
        </div>
      </div>
    </div>
  );
};

export default Login;
