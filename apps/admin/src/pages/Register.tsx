import React, { useState } from 'react';
import axios from 'axios'
import { Link, useNavigate } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Card, CardContent, CardFooter, CardHeader } from '@/components/ui/card';
import { Eye, EyeOff, Loader2 } from 'lucide-react';
import Logo from '@/components/Logo';
import { useToast } from '@/components/ui/use-toast';
import { Checkbox } from '@/components/ui/checkbox';

const Register = () => {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [agreeTerms, setAgreeTerms] = useState(false);
  const { toast } = useToast();
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isSubmitted, setIsSubmitted] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const isStrongPassword = (password: string) => {
    const strongPasswordRegex = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?#&])[A-Za-z\d@$!%*?#&]{8,}$/;
    return strongPasswordRegex.test(password);
  };

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsSubmitting(true); // ✅ Start submitting
    setIsLoading(true);
    setIsSubmitted(false);

    if (!isStrongPassword(password)) {
      toast({
        title: "Weak Password",
        description: "Password must be at least 8 characters and include uppercase, lowercase, number, and special character.",
        variant: "destructive",
      });
      return;
    }

    if (password !== confirmPassword) {
      toast({
        title: "Error",
        description: "Passwords do not match",
        variant: "destructive",
      });
      return;
    }

    if (!agreeTerms) {
      toast({
        title: "Error",
        description: "Please agree to the terms and conditions",
        variant: "destructive",
      });
      return;
    }

    // Combine first and last names into one 'name'

    try {
      const response = await axios.post(`${import.meta.env.VITE_API_BASE_URL}/auth/signup`, {
        firstName,
        lastName,      // send combined name here
        email,
        password,
      });

      toast({
        title: "Registration Successful",
        description: "Your account has been created! Please check your email to verify your account.",
        variant: "default",
      });

      console.log('Signup success:', response.data);
      setIsSubmitted(true); // ✅ Mark as submitted

    } catch (error: any) {
      toast({
        title: "Registration Failed",
        description: error.response?.data?.message || 'An error occurred during registration.',
        variant: "destructive",
      });
      console.error('Signup error:', error);
    } finally {
      setIsSubmitting(false); // ✅ Stop submitting
      setIsLoading(false);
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
                Every Choice Makes a Difference
              </h1>
              <p className="text-lg mb-8 text-chair-dark">
                Join our community today and discover how our wheelchair rental service can enhance mobility and independence in everyday life.
              </p>
              <div className="relative h-64 md:h-96 overflow-hidden rounded-lg shadow-xl">
                <img
                  src="https://images.unsplash.com/photo-1565615833231-e8c91a38a012?fm=jpg&q=60&w=3000&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8Nnx8d2hlZWxjaGFpcnxlbnwwfHwwfHx8MA%3D%3D"
                  alt="People helping each other"
                  className="w-full h-full object-cover"
                />
              </div>
            </div>
          </div>
        </div>

        {/* Right side - Registration Form */}
        <div className="bg-white p-12 flex items-center justify-center">
          <div className="w-full max-w-2xl">
            <Card className="border-chair-primary/20">
              <CardHeader>
                <h2 className="text-2xl font-bold text-chair-primary text-center">Create Account</h2>
                <p className="text-gray-500 text-center">Join RiteWay Medical and start your journey</p>
              </CardHeader>
              <CardContent>
                <form onSubmit={handleRegister} className="space-y-4">
                  <div className="grid grid-cols-2 gap-4">
                    <div className="space-y-2">
                      <label htmlFor="firstName" className="text-sm font-medium text-gray-700">
                        First Name
                      </label>
                      <Input
                        id="firstName"
                        type="text"
                        placeholder="First Name"
                        value={firstName}
                        onChange={(e) => setFirstName(e.target.value)}
                        required
                        className="border-chair-primary/20 focus:border-chair-secondary focus:ring-chair-secondary"
                      />
                    </div>
                    <div className="space-y-2">
                      <label htmlFor="lastName" className="text-sm font-medium text-gray-700">
                        Last Name
                      </label>
                      <Input
                        id="lastName"
                        type="text"
                        placeholder="Last Name"
                        value={lastName}
                        onChange={(e) => setLastName(e.target.value)}
                        required
                        className="border-chair-primary/20 focus:border-chair-secondary focus:ring-chair-secondary"
                      />
                    </div>
                  </div>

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
                      className="border-chair-primary/20 focus:border-chair-secondary focus:ring-chair-secondary"
                    />
                  </div>

                  <div className="space-y-2">
                    <label htmlFor="password" className="text-sm font-medium text-gray-700">
                      Password
                    </label>
                    <div className="relative">
                      <Input
                        id="password"
                        type={showPassword ? "text" : "password"}
                        placeholder="Create a password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        required
                        className="border-chair-primary/20 focus:border-chair-secondary focus:ring-chair-secondary pr-10"
                      />
                      <button
                        type="button"
                        onClick={() => setShowPassword(!showPassword)}
                        className="absolute right-3 top-1/2 transform -translate-y-1/2 text-gray-500"
                      >
                        {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                      </button>
                    </div>
                    <p className="text-xs text-gray-500 mt-1">
                      Must be at least 8 characters and include uppercase, lowercase, number, and special character.
                    </p>
                  </div>

                  <div className="space-y-2">
                    <label htmlFor="confirmPassword" className="text-sm font-medium text-gray-700">
                      Confirm Password
                    </label>
                    <div className="relative">
                      <Input
                        id="confirmPassword"
                        type={showConfirmPassword ? "text" : "password"}
                        placeholder="Confirm your password"
                        value={confirmPassword}
                        onChange={(e) => setConfirmPassword(e.target.value)}
                        required
                        className="border-chair-primary/20 focus:border-chair-secondary focus:ring-chair-secondary pr-10"
                      />
                      <button
                        type="button"
                        onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                        className="absolute right-3 top-1/2 transform -translate-y-1/2 text-gray-500"
                      >
                        {showConfirmPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                      </button>
                    </div>
                  </div>

                  <div className="flex items-center space-x-2">
                    <Checkbox
                      id="terms"
                      checked={agreeTerms}
                      onCheckedChange={(checked) => setAgreeTerms(checked as boolean)}
                    />
                    <label
                      htmlFor="terms"
                      className="text-sm font-medium leading-none peer-disabled:cursor-not-allowed peer-disabled:opacity-70"
                    >
                      I agree to the{" "}
                      <Link to="/terms" className="text-chair-secondary hover:underline">
                        terms and conditions
                      </Link>
                    </label>
                  </div>

                  <Button
                    type="submit"
                    className="w-full bg-chair-primary hover:bg-chair-dark text-white"
                    disabled={isLoading}
                  >
                    {isLoading ? (
                      <>
                        <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                        Creating Account...
                      </>
                    ) : (
                      "Create Account"
                    )}
                  </Button>
                </form>
              </CardContent>
              <CardFooter className="justify-center">
                <p className="text-sm text-gray-500">
                  Already have an account?{" "}
                  <Link to="/signin" className="text-chair-secondary font-semibold hover:underline">
                    Sign In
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

export default Register;
