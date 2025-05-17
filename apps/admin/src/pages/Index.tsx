import React from 'react';
import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import Logo from '@/components/Logo';
import Header from './Header';
import Footer from './Footer';

const Index = () => {
  return (
    <div className="min-h-screen w-full flex flex-col justify-center">
      <Header />

      <main className="flex-1 container w-full max-w-[1200px] mt-[80px] px-4 py-16 md:py-24">
        <div className="max-w-4xl mx-auto text-center ">
          <h1 className="text-4xl md:text-6xl font-bold text-chair-primary mb-6">
            Mobility Solutions for Everyone
          </h1>
          <p className="text-xl md:text-2xl text-gray-700 mb-8">
            Your trusted source for wheelchair rentals in the United States.
            Empowering independence and enhancing accessibility.
          </p>
          <div className="flex flex-col sm:flex-row gap-4 justify-center">
            <Link to="/register">
              <Button size="lg" className="bg-chair-primary md:w-full w-1/2 text-white hover:bg-chair-dark px-8">
                Get Started
              </Button>
            </Link>
            <Link to="">
              <Button size="lg" variant="outline" className="border-chair-secondary md:w-full w-1/2 text-chair-secondary hover:bg-chair-secondary hover:text-white px-8">
                Learn More
              </Button>
            </Link>
          </div>
        </div>

        <div className="mt-16 md:mt-24 grid md:grid-cols-3 gap-6">
          {/* Section 1 */}
          <div className="bg-white p-6 rounded-lg shadow-md border border-chair-primary/10">
            <div className="h-12 w-12 rounded-full bg-chair-light flex items-center justify-center mb-4">
              <svg xmlns="http://www.w3.org/2000/svg" className="h-6 w-6 text-chair-primary" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
              </svg>
            </div>
            <h3 className="text-xl font-semibold text-chair-primary mb-2">Quality Equipment</h3>
            <p className="text-gray-600">
              Our wheelchairs are regularly maintained and cleaned to ensure comfort and reliability.
            </p>
          </div>

          {/* Section 2 */}
          <div className="bg-white p-6 rounded-lg shadow-md border border-chair-primary/10">
            <div className="h-12 w-12 rounded-full bg-chair-light flex items-center justify-center mb-4">
              <svg xmlns="http://www.w3.org/2000/svg" className="h-6 w-6 text-chair-primary" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
              </svg>
            </div>
            <h3 className="text-xl font-semibold text-chair-primary mb-2">Flexible Rentals</h3>
            <p className="text-gray-600">
              Choose from daily, weekly, or monthly rental options to fit your specific needs.
            </p>
          </div>

          {/* Section 3 */}
          <div className="bg-white p-6 rounded-lg shadow-md border border-chair-primary/10">
            <div className="h-12 w-12 rounded-full bg-chair-light flex items-center justify-center mb-4">
              <svg xmlns="http://www.w3.org/2000/svg" className="h-6 w-6 text-chair-primary" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" />
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 11a3 3 0 11-6 0 3 3 0 016 0z" />
              </svg>
            </div>
            <h3 className="text-xl font-semibold text-chair-primary mb-2">Nationwide Delivery</h3>
            <p className="text-gray-600">
              We deliver and pick up from your location anywhere in the United States.
            </p>
          </div>
        </div>
      </main>

      <Footer />
    </div>
  );
};

export default Index;
