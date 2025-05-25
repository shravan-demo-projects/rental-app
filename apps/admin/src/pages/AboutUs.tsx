import React, { useEffect, useState } from "react";
import Header from "./Header";
import Footer from "./Footer";

const AboutUs = () => {
  const [aboutData, setAboutData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    fetch(`${import.meta.env.VITE_API_BASE_URL}/user/about-us`)
      .then((res) => {
        if (!res.ok) throw new Error("Failed to fetch About Us data");
        return res.json();
      })
      .then((data) => {
        setAboutData(data[0]); // backend sends array, take first object
        setLoading(false);
      })
      .catch((err) => {
        setError(err.message);
        setLoading(false);
      });
  }, []);

  return (
    <div className="flex flex-col min-h-screen bg-white mt-[80px] text-gray-800">
      <Header />

      <main className="flex-grow px-6 md:px-20 py-16">
        <div className="max-w-5xl mx-auto space-y-12">
          {/* Static About Us heading */}
          <h1 className="text-4xl font-bold text-center text-teal-800">
            About Us
          </h1>

          {/* Backend content between heading and static sections */}
          {loading ? (
            <p className="text-center text-gray-500">Loading...</p>
          ) : error ? (
            <p className="text-center text-red-600">{error}</p>
          ) : (
            <div className="flex flex-col md:flex-row items-start justify-center gap-10 md:gap-20 max-w-5xl mx-auto">
              <div className=" flex flex-col gap-2 ">
                {aboutData?.title && (
                  <h2 className="md:text-3xl text-2xl font-semibold text-teal-700 mb-2">
                    {aboutData.title}
                  </h2>
                )}
                {aboutData?.description && (
                  <p className="text-lg text-gray-600 text-justify">
                    {aboutData.description}
                  </p>
                )}
              </div>
              {aboutData?.imageUrl && (
                <div className="flex-shrink-0 w-full md:w-1/3 max-w-md">
                  <img
                    src={aboutData.imageUrl}
                    alt="About Us"
                    className="rounded-lg shadow-md w-full h-auto object-contain"
                    style={{ maxHeight: "350px" }}
                  />
                </div>
              )}
            </div>
          )}

          {/* Static sections below */}
          <div className="grid md:grid-cols-2 gap-12">
            <div className="bg-white p-6 rounded-lg shadow-md border border-chair-primary/10">
              <h2 className="text-2xl font-semibold text-teal-700 mb-4">Our Mission</h2>
              <p>
                To empower individuals with reliable medical equipment and thoughtful customer
                service, ensuring everyone has the ability to live independently and with dignity.
              </p>
            </div>
            <div className="bg-white p-6 rounded-lg shadow-md border border-chair-primary/10">
              <h2 className="text-2xl font-semibold text-teal-700 mb-4">Our Vision</h2>
              <p>
                We envision a world where mobility solutions are accessible to all, and no one feels
                limited by physical challenges. Our products are designed with quality, comfort, and
                care.
              </p>
            </div>
          </div>

          <div className="bg-white p-6 rounded-lg shadow-md border border-chair-primary/10">
            <h2 className="text-2xl font-semibold text-teal-700 mb-4">Our Story</h2>
            <p>
              RiteWay Medical began with a simple idea — to create better accessibility options for
              people with limited mobility. From our humble beginnings to becoming a trusted
              provider, our journey has always focused on customer-first innovation.
            </p>
          </div>
        </div>
      </main>

      <Footer />
    </div>
  );
};

export default AboutUs;
