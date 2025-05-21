import React from "react";
import Header from "./Header"; // Adjust the import path as needed
import Footer from "./Footer"; // Adjust the import path as needed

const Contact = () => {
  return (
    <div className="flex flex-col min-h-screen mt-[80px] bg-white text-gray-800">
      <Header />

      <main className="flex-grow px-6 md:px-20 py-16">
        <div className="max-w-3xl mx-auto space-y-12">
          <h1 className="text-4xl font-bold text-center text-teal-800">Contact Us</h1>

          <p className="text-lg text-center text-gray-600">
            We'd love to hear from you! Whether you have questions, feedback, or need support—feel free to reach out.
          </p>

          <form className="space-y-6">
            <div className="flex flex-col">
              <label className="text-sm text-gray-700 mb-2" htmlFor="name">Name</label>
              <input
                type="text"
                id="name"
                className="border border-gray-300 rounded-md p-3 focus:outline-none focus:ring-2 focus:ring-teal-600"
                placeholder="Your Name"
              />
            </div>

            <div className="flex flex-col">
              <label className="text-sm text-gray-700 mb-2" htmlFor="email">Email</label>
              <input
                type="email"
                id="email"
                className="border border-gray-300 rounded-md p-3 focus:outline-none focus:ring-2 focus:ring-teal-600"
                placeholder="you@example.com"
              />
            </div>

            <div className="flex flex-col">
              <label className="text-sm text-gray-700 mb-2" htmlFor="message">Message</label>
              <textarea
                id="message"
                rows={5}
                className="border border-gray-300 rounded-md p-3 focus:outline-none focus:ring-2 focus:ring-teal-600"
                placeholder="Type your message here..."
              />
            </div>

            <button
              type="submit"
              className="bg-teal-700 text-white px-6 py-3 rounded-md hover:bg-teal-800 transition"
            >
              Send Message
            </button>
          </form>
        </div>
      </main>

      <Footer />
    </div>
  );
};

export default Contact;
