import React from "react";
import Header from "./Header"; // Adjust the path if needed
import Footer from "./Footer"; // Adjust the path if needed

const AboutUs = () => {
  return (
    <div className="flex flex-col min-h-screen bg-white mt-[80px] text-gray-800">
      <Header />

      <main className="flex-grow px-6 md:px-20 py-16">
        <div className="max-w-5xl mx-auto space-y-12">
          <h1 className="text-4xl font-bold text-center text-teal-800">About Us</h1>

          <p className="text-lg text-center text-gray-600 max-w-3xl mx-auto">
            RiteWay Medical is dedicated to providing high-quality medical equipment to improve everyday life.
            Our mission is to make mobility and accessibility easier for everyone through innovative solutions.
          </p>

          <div className="grid md:grid-cols-2 gap-12 ">
            <div className="bg-white p-6 rounded-lg shadow-md border border-chair-primary/10">
              <h2 className="text-2xl font-semibold text-teal-700 mb-4 ">Our Mission</h2>
              <p>
                To empower individuals with reliable medical equipment and thoughtful customer service, ensuring everyone has the ability to live independently and with dignity.
              </p>
            </div>
            <div className="bg-white p-6 rounded-lg shadow-md border border-chair-primary/10">
              <h2 className="text-2xl font-semibold text-teal-700 mb-4">Our Vision</h2>
              <p>
                We envision a world where mobility solutions are accessible to all, and no one feels limited by physical challenges. Our products are designed with quality, comfort, and care.
              </p>
            </div>
          </div>

          <div className="bg-white p-6 rounded-lg shadow-md border border-chair-primary/10">
            <h2 className="text-2xl font-semibold text-teal-700 mb-4">Our Story</h2>
            <p>
              RiteWay Medical began with a simple idea — to create better accessibility options for people with limited mobility. From our humble beginnings to becoming a trusted provider, our journey has always focused on customer-first innovation.
            </p>
          </div>
        </div>
      </main>

      <Footer />
    </div>
  );
};

export default AboutUs;
