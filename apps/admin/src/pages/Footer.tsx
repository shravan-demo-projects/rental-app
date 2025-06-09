import React from 'react'
import { motion } from 'framer-motion'
import LogoDark from '@/components/LogoDark'
import { HashLink } from 'react-router-hash-link'

const Footer = () => {
  return (
    <footer
      className=" flex justify-center items-center w-full"
      style={{
        background: 'linear-gradient(to bottom, #236f6a 0%,  #1e3d45 50%, #091836 100%)',
      }}
    >
      <div className="max-w-7xl text-white flex flex-col justify-center items-center pt-[26px] pb-[36px] px-[24px] gap-[48px] md:px-[50px] md:pb-[36px]">
        <LogoDark/>
        <div className="flex flex-col lg:min-w-[900px] md:mib-w-[400px] md:flex-row md:w-full gap-[32px] w-full lg:px-[100px]">
          <div className="w-full flex flex-col gap-[9.9px]">
            <h3 className="text-[15.38px] text-white/90 font-inter">Products</h3>
            <ul className="space-y-2 text-[13.02px] text-gray-400 font-inter">
              <li>
                <HashLink smooth to="" className="hover:text-white">
                  Wheel Chairs
                </HashLink>
              </li>
            </ul>
          </div>
          {/*<div className="w-full flex flex-col gap-[9.9px]">
            <h3 className="text-[15.38px] text-white/90 font-inter">Resources</h3>
            <ul className="space-y-2 text-[13.02px] text-gray-400 font-inter">
              <li>
                <HashLink smooth to="/#Blogs" className="hover:text-white">
                  Blogs
                </HashLink>
              </li>
            </ul>
          </div>*/}
          <div className="w-full flex flex-col gap-[9.9px]">
            <h3 className="text-[15.38px] text-white/90 font-inter">Company</h3>
            <ul className="space-y-2 text-[13.02px] text-gray-400 font-inter">
              <li>
                <a href="/about" className="hover:text-white">
                  About Us
                </a>
              </li>
              <li>
                <a href="/contact" className="hover:text-white">
                  Contact
                </a>
              </li>
            </ul>
          </div>
          <div className="w-full flex flex-col gap-[9.9px]">
            <h3 className="text-[15.38px] text-white/90 font-inter">Legal</h3>
            <ul className="space-y-2 text-[13.02px] text-gray-400 font-inter">
              <li>
                <a href="#" className="hover:text-white">
                  Privacy Policy & Security
                </a>
              </li>
            </ul>
          </div>
        </div>

        <div className="flex flex-col gap-[48px] w-full justify-between items-center">
          {/* Newsletter Subscription (commented out)
          <div className="w-full flex flex-col gap-[12px] max-w-[352px]">
            <div className="w-full">
              <h4 className="text-white/90 text-[18.75px] font-inter">Subscribe to our newsletter</h4>
            </div>
            <div className="h-[48px] w-full flex gap-[12px]">
              <input
                type="text"
                placeholder="airightnow@arnsofttech.com"
                className="text-white/60 text-[13px] max-w-[234px] w-full rounded-[8px] p-[15px] text-center bg-white/10 h-full"
              />
              <motion.button
                whileHover={{ scale: 1.05 }}
                className="bg-gradient-custom text-white text-[13px] h-full rounded-[12px] p-[12px] max-w-[106px] w-full active:ring-1 active:ring-white active:ring-offset-1"
              >
                Subscribe
              </motion.button>
            </div>
          </div>
          */}
          <p className="text-[13.02px] text-white/50">© RiteWay Medical. All rights reserved 2025</p>
        </div>
      </div>
    </footer>
  )
}

export default Footer
