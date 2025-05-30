import React, { useState } from 'react';
import axios from 'axios';
import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Card, CardContent, CardFooter, CardHeader } from '@/components/ui/card';
import { Loader2 } from 'lucide-react';
import Logo from '@/components/Logo';
import { useToast } from '@/components/ui/use-toast';

const ForgotPassword = () => {
  const [email, setEmail] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isSubmitted, setIsSubmitted] = useState(false);
  const { toast } = useToast();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsSubmitting(true);
  
    try {
      const response = await fetch(`${import.meta.env.VITE_API_BASE_URL}/auth/forgot-password`, { // Adjust port if needed
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ email }),
      });
  
      const result = await response.text();
  
      if (response.ok) {
        setIsSubmitted(true);
        toast({
          title: "Reset link sent",
          description: "If an account exists with this email, you will receive a password reset link.",
        });
      } else {
        toast({
          title: "Error",
          description: result || "An error occurred.",
          variant: "destructive",
        });
      }
    } catch (error) {
      toast({
        title: "Network Error",
        description: "Please try again later.",
        variant: "destructive",
      });
    } finally {
      setIsSubmitting(false);
    }
  };
  

  return (
    <div>
      <div className="min-h-screen w-full flex flex-col md:grid md:grid-cols-2">
        {/* Left side - Inspirational Content */}
        <div className="bg-chair-light w-full p-12 flex flex-col justify-center items-center gap-4 relative">
          <div className="mb-6 top-8 left-8 md:top-10 md:left-10">
            <Logo />
          </div>
          <div className='max-w-7xl '>
            <div className="mx-auto">
              <h1 className="text-3xl md:text-4xl font-bold mb-4 text-chair-primary">
                We've Got You Covered
              </h1>
              <p className="text-lg mb-8 text-chair-dark">
                Don't worry about forgetting your password. We'll help you get back on track so you can continue your journey with us.
              </p>
              <div className="relative h-64 md:h-96 overflow-hidden rounded-lg shadow-xl">
                <img 
                  src="https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSiuKbKl8-j_AhdQonOz626oHuDIoGI5STV2vuNwLSDw95p2MeQKVk3aj4eduSHTIvnaK4&usqp=CAU" 
                  alt="" 
                  className="w-full h-full object-cover"
                />
              </div>
            </div>
          </div>
        </div>

        {/* Right side - Password Reset Form */}
        <div className="bg-white p-12 flex items-center justify-center">
          <div className="w-full max-w-2xl">
            <Card className="border-chair-primary/20">
              <CardHeader>
                <h2 className="text-2xl font-bold text-chair-primary text-center">Forgot Password</h2>
                <p className="text-gray-500 text-center">
                  Enter your email to receive a password reset link
                </p>
              </CardHeader>
              <CardContent>
                {!isSubmitted ? (
                  <form onSubmit={handleSubmit} className="space-y-4">
                    <div className="space-y-2">
                      <label htmlFor="email" className="text-sm font-medium text-gray-700">
                        Email Address
                      </label>
                      <Input
                        id="email"
                        type="email"
                        placeholder="Enter your email"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        required
                        className="border-chair-primary/20 focus:border-chair-secondary focus:ring-chair-secondary"
                      />
                    </div>
                    
                    <Button 
                      type="submit" 
                      className="w-full bg-chair-primary hover:bg-chair-dark text-white"
                      disabled={isSubmitting}
                    >
                      {isSubmitting ? "Sending..." : "Send Reset Link"}
                    </Button>
                  </form>
                ) : (
                  <div className="text-center py-4">
                    <div className="mb-4 text-chair-secondary">
                      <svg xmlns="http://www.w3.org/2000/svg" className="h-16 w-16 mx-auto" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3 19v-8.93a2 2 0 01.89-1.664l7-4.666a2 2 0 012.22 0l7 4.666A2 2 0 0121 10.07V19M3 19a2 2 0 002 2h14a2 2 0 002-2M3 19l6.75-4.5M21 19l-6.75-4.5M3 10l6.75 4.5M21 10l-6.75 4.5m0 0l-1.14.76a2 2 0 01-2.22 0l-1.14-.76" />
                      </svg>
                    </div>
                    <h3 className="text-xl font-semibold text-chair-primary mb-2">Check Your Email</h3>
                    <p className="text-gray-600 mb-4">
                      We've sent a password reset link to <span className="font-medium">{email}</span>
                    </p>
                    <p className="text-sm text-gray-500">
                      Didn't receive an email? Check your spam folder or{" "}
                      <button
                        type="button"
                        onClick={() => setIsSubmitted(false)}
                        className="text-chair-secondary hover:underline"
                      >
                        try again
                      </button>
                    </p>
                  </div>
                )}
              </CardContent>
              <CardFooter className="justify-center">
                <p className="text-sm text-gray-500">
                  Remember your password?{" "}
                  <Link to="/signin" className="text-chair-secondary font-semibold hover:underline">
                    Back to Sign In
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

export default ForgotPassword;
